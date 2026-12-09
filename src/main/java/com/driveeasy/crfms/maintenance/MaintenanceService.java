package com.driveeasy.crfms.maintenance;

import com.driveeasy.crfms.booking.BookingRepository;
import com.driveeasy.crfms.booking.BookingStatus;
import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.vehicle.Vehicle;
import com.driveeasy.crfms.vehicle.VehicleRepository;
import com.driveeasy.crfms.vehicle.VehicleStatusService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Requirement 9: service schedule (by km or date), due alerts, history, and the effect on vehicle status. */
@Service
public class MaintenanceService {
    public record DueAlert(Long vehicleId, String vehicle, String reason, int odometer, Integer nextServiceKm, LocalDate nextServiceDate) {}

    private final MaintenanceRepository records;
    private final VehicleRepository vehicles;
    private final BookingRepository bookings;
    private final VehicleStatusService vehicleStatus;
    private final NotificationService notifications;

    public MaintenanceService(MaintenanceRepository records, VehicleRepository vehicles, BookingRepository bookings,
                              VehicleStatusService vehicleStatus, NotificationService notifications) {
        this.records = records;
        this.vehicles = vehicles;
        this.bookings = bookings;
        this.vehicleStatus = vehicleStatus;
        this.notifications = notifications;
    }

    @Transactional
    public MaintenanceRecord schedule(Long vehicleId, MaintenanceType type, LocalDate date, String notes) {
        Vehicle v = vehicles.findById(vehicleId).filter(Vehicle::isActive).orElseThrow(() -> ApiException.notFound("Vehicle not found"));
        if (date.isBefore(LocalDate.now())) throw ApiException.badRequest("Choose today or a future date");
        boolean booked = bookings.findBusyVehicleIds(BookingStatus.ACTIVE, date.atStartOfDay(), date.plusDays(1).atStartOfDay()).contains(vehicleId);
        if (booked) throw ApiException.conflict("The vehicle is already booked on that date. Choose another date.");
        MaintenanceRecord m = new MaintenanceRecord();
        m.setVehicle(v);
        m.setType(type);
        m.setScheduledDate(date);
        m.setNotes(notes);
        return records.save(m);
    }

    @Transactional
    public MaintenanceRecord start(Long id) {
        MaintenanceRecord m = find(id);
        if (m.getStatus() != MaintenanceStatus.SCHEDULED) throw ApiException.conflict("Only scheduled maintenance can be started");
        if (bookings.existsByVehicleIdAndStatusIn(m.getVehicle().getId(), List.of(BookingStatus.PICKED_UP))) {
            throw ApiException.conflict("The vehicle is currently rented out");
        }
        m.setStatus(MaintenanceStatus.IN_PROGRESS);
        records.save(m);
        vehicleStatus.refresh(m.getVehicle());
        return m;
    }

    @Transactional
    public MaintenanceRecord complete(Long id, BigDecimal cost, Integer odometer, String notes) {
        MaintenanceRecord m = find(id);
        if (m.getStatus() != MaintenanceStatus.IN_PROGRESS) throw ApiException.conflict("Start the maintenance first");
        Vehicle v = m.getVehicle();
        if (odometer != null && odometer > v.getOdometer()) v.setOdometer(odometer);
        m.setStatus(MaintenanceStatus.COMPLETED);
        m.setCompletedDate(LocalDate.now());
        m.setOdometerAtService(v.getOdometer());
        m.setCost(cost);
        if (notes != null && !notes.isBlank()) m.setNotes(notes);
        v.resetServicePlan(LocalDate.now());
        records.save(m);
        vehicleStatus.refresh(v);
        return m;
    }

    @Transactional
    public MaintenanceRecord cancel(Long id) {
        MaintenanceRecord m = find(id);
        if (m.getStatus() == MaintenanceStatus.COMPLETED) throw ApiException.conflict("Completed maintenance cannot be cancelled");
        m.setStatus(MaintenanceStatus.CANCELLED);
        records.save(m);
        vehicleStatus.refresh(m.getVehicle());
        return m;
    }

    public List<MaintenanceRecord> history(Long vehicleId) {
        return vehicleId == null ? records.findAllByOrderByScheduledDateDesc() : records.findByVehicleIdOrderByScheduledDateDesc(vehicleId);
    }

    /** Vehicles whose km or date limit is close and that have no maintenance planned yet. */
    public List<DueAlert> dueAlerts() {
        LocalDate today = LocalDate.now();
        List<DueAlert> alerts = new ArrayList<>();
        for (Vehicle v : vehicles.findByActiveTrueOrderByRegistrationNoAsc()) {
            if (!v.isServiceDue(today)) continue;
            if (records.existsByVehicleIdAndStatusIn(v.getId(), List.of(MaintenanceStatus.SCHEDULED, MaintenanceStatus.IN_PROGRESS))) continue;
            String reason = (v.getNextServiceKm() != null && v.getOdometer() >= v.getNextServiceKm() - 500)
                    ? "Odometer " + v.getOdometer() + " km, service due at " + v.getNextServiceKm() + " km"
                    : "Service due on " + v.getNextServiceDate();
            alerts.add(new DueAlert(v.getId(), v.displayName(), reason, v.getOdometer(), v.getNextServiceKm(), v.getNextServiceDate()));
        }
        return alerts;
    }

    /** Called by the daily job: tells the fleet managers once per vehicle until they read the alert. */
    @Transactional
    public void sendDueAlerts() {
        for (DueAlert a : dueAlerts()) {
            notifications.notifyManagers("MAINTENANCE_DUE", "Service due: " + a.vehicle() + ". " + a.reason(), "MAINT-" + a.vehicleId());
        }
    }

    private MaintenanceRecord find(Long id) {
        return records.findById(id).orElseThrow(() -> ApiException.notFound("Maintenance record not found"));
    }
}

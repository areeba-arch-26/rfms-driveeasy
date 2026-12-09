package com.driveeasy.crfms.report;

import com.driveeasy.crfms.billing.InvoiceRepository;
import com.driveeasy.crfms.booking.*;
import com.driveeasy.crfms.feedback.ComplaintRepository;
import com.driveeasy.crfms.feedback.ComplaintStatus;
import com.driveeasy.crfms.feedback.FeedbackRepository;
import com.driveeasy.crfms.maintenance.MaintenanceRecord;
import com.driveeasy.crfms.maintenance.MaintenanceRepository;
import com.driveeasy.crfms.maintenance.MaintenanceService;
import com.driveeasy.crfms.maintenance.MaintenanceStatus;
import com.driveeasy.crfms.notification.NotificationRepository;
import com.driveeasy.crfms.user.AppUserDetails;
import com.driveeasy.crfms.user.Customer;
import com.driveeasy.crfms.user.CustomerRepository;
import com.driveeasy.crfms.user.VerificationStatus;
import com.driveeasy.crfms.vehicle.Vehicle;
import com.driveeasy.crfms.vehicle.VehicleRepository;
import com.driveeasy.crfms.vehicle.VehicleStatus;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** Requirement 12: one dashboard per role. Each method returns plain JSON-friendly data. */
@Service
public class DashboardService {
    private final BookingRepository bookings;
    private final BookingViewAssembler assembler;
    private final CustomerRepository customers;
    private final ComplaintRepository complaints;
    private final FeedbackRepository feedbacks;
    private final DriverAssignmentRepository assignments;
    private final NotificationRepository notifications;
    private final VehicleRepository vehicles;
    private final InvoiceRepository invoices;
    private final MaintenanceRepository maintenanceRecords;
    private final MaintenanceService maintenance;

    public DashboardService(BookingRepository bookings, BookingViewAssembler assembler, CustomerRepository customers,
                            ComplaintRepository complaints, FeedbackRepository feedbacks, DriverAssignmentRepository assignments,
                            NotificationRepository notifications, VehicleRepository vehicles, InvoiceRepository invoices,
                            MaintenanceRepository maintenanceRecords, MaintenanceService maintenance) {
        this.bookings = bookings;
        this.assembler = assembler;
        this.customers = customers;
        this.complaints = complaints;
        this.feedbacks = feedbacks;
        this.assignments = assignments;
        this.notifications = notifications;
        this.vehicles = vehicles;
        this.invoices = invoices;
        this.maintenanceRecords = maintenanceRecords;
        this.maintenance = maintenance;
    }

    public Map<String, Object> forUser(AppUserDetails me) {
        return switch (me.getRole()) {
            case CUSTOMER -> customer(me);
            case BRANCH_STAFF -> staff(me);
            case DRIVER -> driver(me);
            case FLEET_MANAGER, ADMIN -> management(me);
        };
    }

    private Map<String, Object> customer(AppUserDetails me) {
        Customer c = customers.findById(me.getId()).orElseThrow();
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("role", "CUSTOMER");
        d.put("verificationStatus", c.getVerificationStatus() == null ? VerificationStatus.NOT_SUBMITTED.name() : c.getVerificationStatus().name());
        d.put("blacklisted", c.isBlacklistedCustomer());
        d.put("upcomingBookings", bookings.countByCustomerIdAndStatusIn(me.getId(), List.of(BookingStatus.CONFIRMED, BookingStatus.AWAITING_AGREEMENT)));
        d.put("activeRentals", bookings.countByCustomerIdAndStatusIn(me.getId(), List.of(BookingStatus.PICKED_UP)));
        d.put("completedRentals", bookings.countByCustomerIdAndStatusIn(me.getId(), List.of(BookingStatus.COMPLETED)));
        d.put("unreadNotifications", notifications.countByUserIdAndReadFlagFalse(me.getId()));
        d.put("currentBookings", assembler.views(bookings.findByCustomerIdOrderByStartAtDesc(me.getId()).stream().filter(Booking::isActive).toList()));
        return d;
    }

    private Map<String, Object> staff(AppUserDetails me) {
        LocalDate today = LocalDate.now();
        Long branchId = me.getBranchId();
        List<Booking> pickups = bookings.findByStatus(BookingStatus.CONFIRMED).stream()
                .filter(b -> b.getStartAt().toLocalDate().equals(today))
                .filter(b -> branchId == null || b.getPickupBranch().getId().equals(branchId)).toList();
        List<Booking> returns = bookings.findByStatus(BookingStatus.PICKED_UP).stream()
                .filter(b -> b.getEndAt().toLocalDate().equals(today) || b.getEndAt().isBefore(LocalDateTime.now()))
                .filter(b -> branchId == null || b.getReturnBranch().getId().equals(branchId)).toList();
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("role", "BRANCH_STAFF");
        d.put("pendingVerifications", customers.findByVerificationStatusOrderByCreatedAtAsc(VerificationStatus.PENDING).size());
        d.put("pickupsToday", assembler.views(pickups));
        d.put("returnsDue", assembler.views(returns));
        d.put("awaitingAgreement", bookings.countByStatus(BookingStatus.AWAITING_AGREEMENT));
        d.put("openComplaints", complaints.countByStatus(ComplaintStatus.OPEN));
        d.put("unreadNotifications", notifications.countByUserIdAndReadFlagFalse(me.getId()));
        return d;
    }

    private Map<String, Object> driver(AppUserDetails me) {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("role", "DRIVER");
        d.put("assignedTrips", assignments.countByDriverIdAndTripStatusIn(me.getId(), List.of(TripStatus.ASSIGNED)));
        d.put("tripsOnRoad", assignments.countByDriverIdAndTripStatusIn(me.getId(), List.of(TripStatus.ON_TRIP)));
        d.put("completedTrips", assignments.countByDriverIdAndTripStatusIn(me.getId(), List.of(TripStatus.COMPLETED)));
        d.put("unreadNotifications", notifications.countByUserIdAndReadFlagFalse(me.getId()));
        return d;
    }

    private Map<String, Object> management(AppUserDetails me) {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("role", me.getRole().name());

        List<Map<String, Object>> revenue = new ArrayList<>();
        for (Object[] row : invoices.revenueByBranch()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("branch", row[0]);
            m.put("revenue", row[1]);
            revenue.add(m);
        }
        d.put("revenuePerBranch", revenue);
        BigDecimal total = invoices.totalRevenue();
        d.put("totalRevenue", total == null ? BigDecimal.ZERO : total);

        d.put("activeRentals", bookings.countByStatus(BookingStatus.PICKED_UP));
        List<Booking> late = bookings.findByStatusAndEndAtBefore(BookingStatus.PICKED_UP, LocalDateTime.now());
        d.put("lateRentals", assembler.views(late));

        List<Map<String, Object>> top = new ArrayList<>();
        for (Object[] row : bookings.mostRented(BookingStatus.CANCELLED, PageRequest.of(0, 5))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("registrationNo", row[0]);
            m.put("vehicle", row[1] + " " + row[2]);
            m.put("bookings", row[3]);
            top.add(m);
        }
        d.put("mostRentedVehicles", top);

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (VehicleStatus s : VehicleStatus.values()) byStatus.put(s.name(), 0L);
        List<Vehicle> fleet = vehicles.findByActiveTrueOrderByRegistrationNoAsc();
        for (Vehicle v : fleet) byStatus.merge(v.getStatus().name(), 1L, Long::sum);
        long inUse = byStatus.get(VehicleStatus.RENTED.name()) + byStatus.get(VehicleStatus.BOOKED.name());
        Map<String, Object> usage = new LinkedHashMap<>();
        usage.put("totalVehicles", fleet.size());
        usage.put("byStatus", byStatus);
        usage.put("utilizationPercent", fleet.isEmpty() ? 0 : Math.round(inUse * 100.0 / fleet.size()));
        d.put("fleetUsage", usage);

        d.put("maintenanceDue", maintenance.dueAlerts());
        List<Map<String, Object>> planned = new ArrayList<>();
        for (MaintenanceRecord m : maintenanceRecords.findByStatusInOrderByScheduledDateAsc(List.of(MaintenanceStatus.SCHEDULED, MaintenanceStatus.IN_PROGRESS))) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", m.getId());
            row.put("vehicle", m.getVehicle().displayName());
            row.put("status", m.getStatus().name());
            row.put("scheduledDate", m.getScheduledDate());
            planned.add(row);
        }
        d.put("maintenancePlanned", planned);

        d.put("driverNeeded", bookings.findAllByOrderByStartAtDesc().stream()
                .filter(b -> b.isWithDriver() && b.isActive() && b.getStatus() != BookingStatus.PICKED_UP
                        && !assignments.existsByBookingIdAndTripStatusIn(b.getId(), List.of(TripStatus.ASSIGNED, TripStatus.ON_TRIP))).count());
        d.put("openComplaints", complaints.countByStatus(ComplaintStatus.OPEN));
        Double avg = feedbacks.averageRating();
        d.put("averageRating", avg == null ? null : Math.round(avg * 10.0) / 10.0);
        d.put("unreadNotifications", notifications.countByUserIdAndReadFlagFalse(me.getId()));
        return d;
    }
}

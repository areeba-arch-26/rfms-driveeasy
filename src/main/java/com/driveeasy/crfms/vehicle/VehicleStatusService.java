package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.booking.BookingRepository;
import com.driveeasy.crfms.booking.BookingStatus;
import com.driveeasy.crfms.maintenance.MaintenanceRecord;
import com.driveeasy.crfms.maintenance.MaintenanceRepository;
import com.driveeasy.crfms.maintenance.MaintenanceStatus;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Requirement 4: the vehicle status is never typed in by hand.
 * After every booking / pickup / return / maintenance change, refresh() works the status out from the data.
 */
@Service
public class VehicleStatusService {
    private final VehicleRepository vehicles;
    private final BookingRepository bookings;
    private final MaintenanceRepository maintenance;

    public VehicleStatusService(VehicleRepository vehicles, BookingRepository bookings, MaintenanceRepository maintenance) {
        this.vehicles = vehicles;
        this.bookings = bookings;
        this.maintenance = maintenance;
    }

    public VehicleStatus refresh(Vehicle v) {
        VehicleStatus status;
        if (maintenance.existsByVehicleIdAndStatus(v.getId(), MaintenanceStatus.IN_PROGRESS)) {
            status = VehicleStatus.UNDER_MAINTENANCE;
        } else if (bookings.existsByVehicleIdAndStatusIn(v.getId(), List.of(BookingStatus.PICKED_UP))) {
            status = VehicleStatus.RENTED;
        } else if (bookings.existsByVehicleIdAndStatusIn(v.getId(), List.of(BookingStatus.CONFIRMED, BookingStatus.AWAITING_AGREEMENT))) {
            status = VehicleStatus.BOOKED;
        } else {
            status = VehicleStatus.AVAILABLE;
        }
        v.setStatus(status);
        vehicles.save(v);
        return status;
    }
}

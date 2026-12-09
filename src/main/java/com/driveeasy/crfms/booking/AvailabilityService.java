package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.maintenance.MaintenanceRepository;
import com.driveeasy.crfms.maintenance.MaintenanceStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/** One place that answers "is this vehicle free for these dates?" (bookings and maintenance both block it). */
@Service
public class AvailabilityService {
    private final BookingRepository bookings;
    private final MaintenanceRepository maintenance;

    public AvailabilityService(BookingRepository bookings, MaintenanceRepository maintenance) {
        this.bookings = bookings;
        this.maintenance = maintenance;
    }

    public Set<Long> unavailableVehicleIds(LocalDateTime from, LocalDateTime to) {
        Set<Long> blocked = new HashSet<>(bookings.findBusyVehicleIds(BookingStatus.ACTIVE, from, to));
        blocked.addAll(maintenance.findBlockedVehicleIds(MaintenanceStatus.IN_PROGRESS, MaintenanceStatus.SCHEDULED,
                from.toLocalDate(), to.toLocalDate()));
        return blocked;
    }

    public boolean isAvailable(Long vehicleId, LocalDateTime from, LocalDateTime to) {
        return !unavailableVehicleIds(from, to).contains(vehicleId);
    }
}

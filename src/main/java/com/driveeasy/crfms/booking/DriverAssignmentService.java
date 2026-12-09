package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.user.Driver;
import com.driveeasy.crfms.user.DriverRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Requirement 6: assign available drivers to bookings; drivers see their trips and update the status. */
@Service
public class DriverAssignmentService {
    private final DriverAssignmentRepository assignments;
    private final BookingRepository bookings;
    private final DriverRepository drivers;
    private final NotificationService notifications;

    public DriverAssignmentService(DriverAssignmentRepository assignments, BookingRepository bookings,
                                   DriverRepository drivers, NotificationService notifications) {
        this.assignments = assignments;
        this.bookings = bookings;
        this.drivers = drivers;
        this.notifications = notifications;
    }

    /** Active drivers with no other trip overlapping this booking's dates. */
    public List<Driver> availableDrivers(Long bookingId) {
        Booking b = findBooking(bookingId);
        Set<Long> busy = new HashSet<>(assignments.findBusyDriverIds(TripStatus.ACTIVE, b.getStartAt(), b.getEndAt()));
        assignments.findFirstByBookingIdAndTripStatusIn(bookingId, TripStatus.ACTIVE).ifPresent(a -> busy.remove(a.getDriver().getId()));
        return drivers.findByActiveTrueOrderByNameAsc().stream().filter(d -> !busy.contains(d.getId())).toList();
    }

    @Transactional
    public DriverAssignment assign(Long bookingId, Long driverId, Long assignedById) {
        Booking b = findBooking(bookingId);
        if (!b.isWithDriver()) throw ApiException.badRequest("This booking is self-drive");
        if (b.getStatus() != BookingStatus.CONFIRMED && b.getStatus() != BookingStatus.AWAITING_AGREEMENT) {
            throw ApiException.conflict("A driver can only be assigned before the rental starts");
        }
        Driver d = drivers.findById(driverId).filter(Driver::isActive).orElseThrow(() -> ApiException.notFound("Driver not found"));
        if (availableDrivers(bookingId).stream().noneMatch(x -> x.getId().equals(driverId))) {
            throw ApiException.conflict("This driver already has another trip at that time");
        }
        assignments.findFirstByBookingIdAndTripStatusIn(bookingId, TripStatus.ACTIVE).ifPresent(old -> {
            old.setTripStatus(TripStatus.CANCELLED);
            assignments.save(old);
        });
        DriverAssignment a = new DriverAssignment();
        a.setBooking(b);
        a.setDriver(d);
        a.setAssignedById(assignedById);
        assignments.save(a);
        notifications.notifyUser(d, "TRIP_ASSIGNED", "New trip assigned: booking #" + b.getId() + " starting " + b.getStartAt().toString().replace('T', ' '));
        notifications.notifyUser(b.getCustomer(), "DRIVER_ASSIGNED", "Driver " + d.getName() + " has been assigned to your booking #" + b.getId());
        return a;
    }

    public List<DriverAssignment> tripsOf(Long driverId) {
        return assignments.findByDriverIdOrderByBookingStartAtDesc(driverId);
    }

    @Transactional
    public DriverAssignment updateStatus(Long assignmentId, Long driverId, TripStatus next) {
        DriverAssignment a = assignments.findById(assignmentId).orElseThrow(() -> ApiException.notFound("Trip not found"));
        if (!a.getDriver().getId().equals(driverId)) throw ApiException.forbidden("This is not your trip");
        boolean ok = (a.getTripStatus() == TripStatus.ASSIGNED && next == TripStatus.ON_TRIP)
                || (a.getTripStatus() == TripStatus.ON_TRIP && next == TripStatus.COMPLETED);
        if (!ok) throw ApiException.badRequest("A trip goes ASSIGNED, then ON_TRIP, then COMPLETED");
        a.setTripStatus(next);
        return assignments.save(a);
    }

    private Booking findBooking(Long id) {
        return bookings.findById(id).orElseThrow(() -> ApiException.notFound("Booking not found"));
    }
}

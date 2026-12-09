package com.driveeasy.crfms.notification;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.booking.BookingRepository;
import com.driveeasy.crfms.booking.BookingStatus;
import com.driveeasy.crfms.maintenance.MaintenanceService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** Requirement 10: pickup reminders, return reminders, late-return alerts and maintenance alerts (every 5 minutes). */
@Service
public class ReminderService {
    private final BookingRepository bookings;
    private final NotificationService notifications;
    private final MaintenanceService maintenance;

    public ReminderService(BookingRepository bookings, NotificationService notifications, MaintenanceService maintenance) {
        this.bookings = bookings;
        this.notifications = notifications;
        this.maintenance = maintenance;
    }

    @Scheduled(fixedDelay = 300_000, initialDelay = 60_000)
    @Transactional
    public void scheduledRun() {
        runNow();
    }

    @Transactional
    public Map<String, Integer> runNow() {
        LocalDateTime now = LocalDateTime.now();
        int pickup = 0, ret = 0, late = 0;

        for (Booking b : bookings.findByStatusAndStartAtBetween(BookingStatus.CONFIRMED, now, now.plusHours(24))) {
            if (b.isPickupReminderSent()) continue;
            notifications.notifyUser(b.getCustomer(), "PICKUP_REMINDER", "Reminder: pick up " + b.getVehicle().displayName() + " at "
                    + b.getPickupBranch().getName() + " on " + b.getStartAt().toString().replace('T', ' '));
            b.setPickupReminderSent(true);
            bookings.save(b);
            pickup++;
        }
        for (Booking b : bookings.findByStatusAndEndAtBetween(BookingStatus.PICKED_UP, now, now.plusHours(24))) {
            if (b.isReturnReminderSent()) continue;
            notifications.notifyUser(b.getCustomer(), "RETURN_REMINDER", "Reminder: return " + b.getVehicle().displayName() + " at "
                    + b.getReturnBranch().getName() + " by " + b.getEndAt().toString().replace('T', ' '));
            b.setReturnReminderSent(true);
            bookings.save(b);
            ret++;
        }
        for (Booking b : bookings.findByStatusAndEndAtBefore(BookingStatus.PICKED_UP, now)) {
            if (b.isLateNotified()) continue;
            notifications.notifyUser(b.getCustomer(), "LATE_RETURN", "Your rental #" + b.getId() + " is overdue. Late fines apply per hour until the vehicle is returned.");
            notifications.notifyBranchStaff(b.getReturnBranch().getId(), "LATE_RETURN", "Rental #" + b.getId() + " (" + b.getVehicle().displayName() + ") is late.");
            notifications.notifyManagers("LATE_RETURN", "Rental #" + b.getId() + " (" + b.getVehicle().displayName() + ") is late.", "LATE-" + b.getId());
            b.setLateNotified(true);
            bookings.save(b);
            late++;
        }
        maintenance.sendDueAlerts();

        Map<String, Integer> summary = new LinkedHashMap<>();
        summary.put("pickupReminders", pickup);
        summary.put("returnReminders", ret);
        summary.put("lateAlerts", late);
        return summary;
    }
}

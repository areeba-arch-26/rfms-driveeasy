package com.driveeasy.crfms.notification;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Lets the admin / fleet manager run the reminder checks right now (useful in the demo). */
@RestController
@RequestMapping("/api/admin")
public class ReminderController {
    private final ReminderService reminders;

    public ReminderController(ReminderService reminders) { this.reminders = reminders; }

    @PostMapping("/run-checks")
    @PreAuthorize("hasAnyRole('ADMIN','FLEET_MANAGER')")
    public Map<String, Integer> runChecks() {
        return reminders.runNow();
    }
}

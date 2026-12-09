package com.driveeasy.crfms.notification;

import com.driveeasy.crfms.user.BranchStaffRepository;
import com.driveeasy.crfms.user.FleetManagerRepository;
import com.driveeasy.crfms.user.User;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NotificationService {
    private final List<Notifier> notifiers;
    private final NotificationRepository repository;
    private final FleetManagerRepository managers;
    private final BranchStaffRepository staff;

    public NotificationService(List<Notifier> notifiers, NotificationRepository repository,
                               FleetManagerRepository managers, BranchStaffRepository staff) {
        this.notifiers = notifiers;
        this.repository = repository;
        this.managers = managers;
        this.staff = staff;
    }

    public void notifyUser(User user, String type, String message) {
        notifyUser(user, type, message, null);
    }

    public void notifyUser(User user, String type, String message, String referenceKey) {
        for (Notifier n : notifiers) {
            n.send(user, type, message, referenceKey);
        }
    }

    public void notifyManagers(String type, String message, String referenceKey) {
        for (User m : managers.findAll()) {
            if (referenceKey != null && repository.existsByUserIdAndReferenceKeyAndReadFlagFalse(m.getId(), referenceKey)) continue;
            notifyUser(m, type, message, referenceKey);
        }
    }

    public void notifyAllBranchStaff(String type, String message) {
        for (User s : staff.findAll()) {
            notifyUser(s, type, message, null);
        }
    }

    public void notifyBranchStaff(Long branchId, String type, String message) {
        if (branchId == null) return;
        for (User s : staff.findByBranchId(branchId)) {
            notifyUser(s, type, message, null);
        }
    }
}

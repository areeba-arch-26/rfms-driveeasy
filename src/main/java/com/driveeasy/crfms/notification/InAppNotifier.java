package com.driveeasy.crfms.notification;

import com.driveeasy.crfms.user.User;
import org.springframework.stereotype.Component;

/** Requirement 10: in-app alerts stored in the database and shown in the bell menu. */
@Component
public class InAppNotifier implements Notifier {
    private final NotificationRepository repository;

    public InAppNotifier(NotificationRepository repository) { this.repository = repository; }

    @Override
    public void send(User user, String type, String message, String referenceKey) {
        Notification n = new Notification();
        n.setUser(user);
        n.setType(type);
        n.setMessage(message);
        n.setReferenceKey(referenceKey);
        repository.save(n);
    }
}

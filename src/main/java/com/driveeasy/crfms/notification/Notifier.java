package com.driveeasy.crfms.notification;

import com.driveeasy.crfms.user.User;

/**
 * Dependency Inversion + Open/Closed: NotificationService only knows this interface.
 * A new channel (email, WhatsApp) is a new class that implements it; no existing class changes.
 */
public interface Notifier {
    void send(User user, String type, String message, String referenceKey);
}

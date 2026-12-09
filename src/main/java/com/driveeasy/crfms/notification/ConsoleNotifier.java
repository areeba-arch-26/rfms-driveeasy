package com.driveeasy.crfms.notification;

import com.driveeasy.crfms.user.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Simulated SMS channel: it only writes to the log. It shows how a second Notifier plugs in without changing anything else. */
@Component
public class ConsoleNotifier implements Notifier {
    private static final Logger log = LoggerFactory.getLogger(ConsoleNotifier.class);

    @Override
    public void send(User user, String type, String message, String referenceKey) {
        log.info("[SMS simulated] to {} ({}): {}", user.getName(), user.getPhone(), message);
    }
}

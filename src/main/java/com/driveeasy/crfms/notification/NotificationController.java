package com.driveeasy.crfms.notification;

import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.user.AppUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    public record NotificationView(Long id, String type, String message, boolean read, LocalDateTime createdAt) {
        static NotificationView of(Notification n) {
            return new NotificationView(n.getId(), n.getType(), n.getMessage(), n.isReadFlag(), n.getCreatedAt());
        }
    }

    private final NotificationRepository repository;

    public NotificationController(NotificationRepository repository) { this.repository = repository; }

    @GetMapping
    public List<NotificationView> mine(@AuthenticationPrincipal AppUserDetails me) {
        return repository.findByUserIdOrderByCreatedAtDesc(me.getId()).stream().map(NotificationView::of).toList();
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unread(@AuthenticationPrincipal AppUserDetails me) {
        return Map.of("count", repository.countByUserIdAndReadFlagFalse(me.getId()));
    }

    @PostMapping("/{id}/read")
    public void read(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails me) {
        Notification n = repository.findById(id).orElseThrow(() -> ApiException.notFound("Notification not found"));
        if (!n.getUser().getId().equals(me.getId())) throw ApiException.forbidden("Not your notification");
        n.setReadFlag(true);
        repository.save(n);
    }

    @PostMapping("/read-all")
    public void readAll(@AuthenticationPrincipal AppUserDetails me) {
        List<Notification> unread = repository.findByUserIdAndReadFlagFalse(me.getId());
        unread.forEach(n -> n.setReadFlag(true));
        repository.saveAll(unread);
    }
}

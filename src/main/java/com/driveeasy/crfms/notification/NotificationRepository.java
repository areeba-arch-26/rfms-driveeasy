package com.driveeasy.crfms.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Notification> findByUserIdAndReadFlagFalse(Long userId);
    long countByUserIdAndReadFlagFalse(Long userId);
    boolean existsByUserIdAndReferenceKeyAndReadFlagFalse(Long userId, String referenceKey);
}

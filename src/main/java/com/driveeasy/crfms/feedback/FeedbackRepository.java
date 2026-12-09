package com.driveeasy.crfms.feedback;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    boolean existsByBookingId(Long bookingId);
    List<Feedback> findAllByOrderByCreatedAtDesc();
    List<Feedback> findByCustomerIdOrderByCreatedAtDesc(Long customerId);

    @Query("select avg(f.rating) from Feedback f")
    Double averageRating();
}

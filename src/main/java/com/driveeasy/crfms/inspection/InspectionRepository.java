package com.driveeasy.crfms.inspection;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InspectionRepository extends JpaRepository<Inspection, Long> {
    Optional<Inspection> findFirstByBookingIdAndType(Long bookingId, InspectionType type);
    List<Inspection> findByBookingIdOrderByCreatedAtAsc(Long bookingId);
}

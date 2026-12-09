package com.driveeasy.crfms.feedback;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    List<Complaint> findAllByOrderByCreatedAtDesc();
    List<Complaint> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    long countByStatus(ComplaintStatus status);
}

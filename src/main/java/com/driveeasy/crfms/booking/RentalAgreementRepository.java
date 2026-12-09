package com.driveeasy.crfms.booking;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RentalAgreementRepository extends JpaRepository<RentalAgreement, Long> {
    Optional<RentalAgreement> findByBookingId(Long bookingId);
}

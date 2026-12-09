package com.driveeasy.crfms.vehicle;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    List<Vehicle> findByActiveTrueOrderByRegistrationNoAsc();
    List<Vehicle> findByActiveTrueAndBranchIdOrderByRegistrationNoAsc(Long branchId);
    long countByBranchIdAndActiveTrue(Long branchId);
    long countByCategoryId(Long categoryId);
    boolean existsByRegistrationNoIgnoreCase(String registrationNo);

    /** Row lock: two customers booking the same car at the same time are processed one after the other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Vehicle v where v.id = :id")
    Optional<Vehicle> lockById(@Param("id") Long id);
}

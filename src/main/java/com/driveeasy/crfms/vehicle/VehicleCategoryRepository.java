package com.driveeasy.crfms.vehicle;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VehicleCategoryRepository extends JpaRepository<VehicleCategory, Long> {
    List<VehicleCategory> findAllByOrderByNameAsc();
    Optional<VehicleCategory> findByNameIgnoreCase(String name);
}

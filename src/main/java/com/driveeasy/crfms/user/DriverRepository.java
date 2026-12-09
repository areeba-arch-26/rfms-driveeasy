package com.driveeasy.crfms.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DriverRepository extends JpaRepository<Driver, Long> {
    List<Driver> findByActiveTrueOrderByNameAsc();
}

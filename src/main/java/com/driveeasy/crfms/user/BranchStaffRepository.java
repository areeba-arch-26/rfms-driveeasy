package com.driveeasy.crfms.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BranchStaffRepository extends JpaRepository<BranchStaff, Long> {
    List<BranchStaff> findByBranchId(Long branchId);
}

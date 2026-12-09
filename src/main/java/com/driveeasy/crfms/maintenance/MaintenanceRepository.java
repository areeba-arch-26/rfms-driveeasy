package com.driveeasy.crfms.maintenance;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface MaintenanceRepository extends JpaRepository<MaintenanceRecord, Long> {
    boolean existsByVehicleIdAndStatus(Long vehicleId, MaintenanceStatus status);
    boolean existsByVehicleIdAndStatusIn(Long vehicleId, Collection<MaintenanceStatus> statuses);
    List<MaintenanceRecord> findAllByOrderByScheduledDateDesc();
    List<MaintenanceRecord> findByVehicleIdOrderByScheduledDateDesc(Long vehicleId);
    List<MaintenanceRecord> findByStatusInOrderByScheduledDateAsc(Collection<MaintenanceStatus> statuses);

    /** Vehicles that cannot be booked: in the workshop now, or a service is scheduled inside the booking dates. */
    @Query("select distinct m.vehicle.id from MaintenanceRecord m where m.status = :inProgress "
            + "or (m.status = :scheduled and m.scheduledDate between :periodFrom and :periodTo)")
    List<Long> findBlockedVehicleIds(@Param("inProgress") MaintenanceStatus inProgress,
                                     @Param("scheduled") MaintenanceStatus scheduled,
                                     @Param("periodFrom") LocalDate from, @Param("periodTo") LocalDate to);
}

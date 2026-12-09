package com.driveeasy.crfms.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DriverAssignmentRepository extends JpaRepository<DriverAssignment, Long> {
    Optional<DriverAssignment> findFirstByBookingIdAndTripStatusIn(Long bookingId, Collection<TripStatus> statuses);
    boolean existsByBookingIdAndTripStatusIn(Long bookingId, Collection<TripStatus> statuses);
    List<DriverAssignment> findByDriverIdOrderByBookingStartAtDesc(Long driverId);
    long countByDriverIdAndTripStatusIn(Long driverId, Collection<TripStatus> statuses);

    @Query("select distinct a.driver.id from DriverAssignment a where a.tripStatus in :statuses "
            + "and a.booking.startAt < :periodTo and a.booking.endAt > :periodFrom")
    List<Long> findBusyDriverIds(@Param("statuses") Collection<TripStatus> statuses,
                                 @Param("periodFrom") LocalDateTime from, @Param("periodTo") LocalDateTime to);
}

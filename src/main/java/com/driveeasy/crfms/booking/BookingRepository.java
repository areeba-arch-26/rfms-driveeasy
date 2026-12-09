package com.driveeasy.crfms.booking;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByCustomerIdOrderByStartAtDesc(Long customerId);
    List<Booking> findAllByOrderByStartAtDesc();
    List<Booking> findByStatus(BookingStatus status);
    long countByStatus(BookingStatus status);
    long countByCustomerIdAndStatusIn(Long customerId, Collection<BookingStatus> statuses);
    boolean existsByVehicleIdAndStatusIn(Long vehicleId, Collection<BookingStatus> statuses);
    List<Booking> findByStatusAndEndAtBefore(BookingStatus status, LocalDateTime time);
    List<Booking> findByStatusAndStartAtBetween(BookingStatus status, LocalDateTime from, LocalDateTime to);
    List<Booking> findByStatusAndEndAtBetween(BookingStatus status, LocalDateTime from, LocalDateTime to);

    /** Vehicles that already have an active booking overlapping [from, to). Used for search and double-booking checks. */
    @Query("select distinct b.vehicle.id from Booking b where b.status in :statuses and b.startAt < :periodTo and b.endAt > :periodFrom")
    List<Long> findBusyVehicleIds(@Param("statuses") Collection<BookingStatus> statuses,
                                  @Param("periodFrom") LocalDateTime from, @Param("periodTo") LocalDateTime to);

    @Query("select v.registrationNo, v.make, v.model, count(b) from Booking b join b.vehicle v "
            + "where b.status <> :excluded group by v.id, v.registrationNo, v.make, v.model order by count(b) desc")
    List<Object[]> mostRented(@Param("excluded") BookingStatus excluded, Pageable pageable);
}

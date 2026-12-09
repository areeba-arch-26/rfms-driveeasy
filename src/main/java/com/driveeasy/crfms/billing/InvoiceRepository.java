package com.driveeasy.crfms.billing;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByBookingId(Long bookingId);
    boolean existsByBookingId(Long bookingId);

    @Query("select br.name, sum(i.subtotal) from Invoice i join i.booking b join b.pickupBranch br "
            + "group by br.name order by sum(i.subtotal) desc")
    List<Object[]> revenueByBranch();

    @Query("select sum(i.subtotal) from Invoice i")
    BigDecimal totalRevenue();
}

package com.driveeasy.crfms.billing;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.common.Money;
import com.driveeasy.crfms.vehicle.VehicleCategory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Requirement 8: builds the invoice. It knows no pricing rule itself: it asks every ChargeCalculator
 * it was given (Spring injects all of them) and adds up the lines.
 */
@Service
public class BillingService {
    private final List<ChargeCalculator> calculators;
    private final InvoiceRepository invoices;

    public BillingService(List<ChargeCalculator> calculators, InvoiceRepository invoices) {
        this.calculators = calculators;
        this.invoices = invoices;
    }

    /** Rental days are counted in started 24 hour blocks, at least one. */
    public long billableDays(LocalDateTime start, LocalDateTime end) {
        long minutes = Duration.between(start, end).toMinutes();
        return Math.max(1, (long) Math.ceil(minutes / (60.0 * 24.0)));
    }

    /** Price shown to the customer before booking. */
    public BigDecimal estimateRent(VehicleCategory c, LocalDateTime start, LocalDateTime end, boolean withDriver, boolean differentBranch) {
        BigDecimal days = BigDecimal.valueOf(billableDays(start, end));
        BigDecimal total = c.getDailyRate().multiply(days);
        if (withDriver) total = total.add(c.getDriverDailyRate().multiply(days));
        if (differentBranch) total = total.add(c.getDifferentBranchFee());
        return Money.round(total);
    }

    @Transactional
    public Invoice generateInvoice(ChargeContext ctx) {
        Booking b = ctx.booking();
        Invoice invoice = new Invoice();
        invoice.setBooking(b);
        invoice.setInvoiceNumber("INV-" + DateTimeFormatter.ofPattern("yyyyMMdd").format(ctx.returnedAt()) + "-" + b.getId());

        BigDecimal subtotal = BigDecimal.ZERO;
        for (ChargeCalculator calc : calculators) {
            for (ChargeLine line : calc.calculate(ctx)) {
                invoice.addLine(line.type(), line.description(), line.amount());
                subtotal = subtotal.add(line.amount());
            }
        }
        BigDecimal deposit = b.getDepositAmount();
        invoice.setSubtotal(Money.round(subtotal));
        invoice.setDepositApplied(Money.round(subtotal.min(deposit)));
        invoice.setRefundAmount(Money.round(deposit.subtract(subtotal).max(BigDecimal.ZERO)));
        invoice.setBalanceDue(Money.round(subtotal.subtract(deposit).max(BigDecimal.ZERO)));
        return invoices.save(invoice);
    }
}

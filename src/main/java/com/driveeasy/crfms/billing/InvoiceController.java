package com.driveeasy.crfms.billing;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.booking.BookingService;
import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.user.AppUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {
    public record LineView(String type, String description, BigDecimal amount) {}
    public record InvoiceView(Long id, String invoiceNumber, Long bookingId, String customerName, String vehicle,
                              LocalDateTime issuedAt, LocalDateTime startAt, LocalDateTime endAt, LocalDateTime returnedAt,
                              List<LineView> lines, BigDecimal subtotal, BigDecimal depositPaid, BigDecimal depositApplied,
                              BigDecimal refundAmount, BigDecimal balanceDue) {
        public static InvoiceView of(Invoice i) {
            Booking b = i.getBooking();
            return new InvoiceView(i.getId(), i.getInvoiceNumber(), b.getId(), b.getCustomer().getName(), b.getVehicle().displayName(),
                    i.getCreatedAt(), b.getStartAt(), b.getEndAt(), b.getActualReturnAt(),
                    i.getLines().stream().map(l -> new LineView(l.getLineType(), l.getDescription(), l.getAmount())).toList(),
                    i.getSubtotal(), b.getDepositAmount(), i.getDepositApplied(), i.getRefundAmount(), i.getBalanceDue());
        }
    }

    private final InvoiceRepository invoices;
    private final BookingService bookingService;

    public InvoiceController(InvoiceRepository invoices, BookingService bookingService) {
        this.invoices = invoices;
        this.bookingService = bookingService;
    }

    @GetMapping("/booking/{bookingId}")
    public InvoiceView byBooking(@PathVariable Long bookingId, @AuthenticationPrincipal AppUserDetails me) {
        bookingService.getAuthorized(bookingId, me);
        return InvoiceView.of(invoices.findByBookingId(bookingId).orElseThrow(() -> ApiException.notFound("No invoice for this booking yet")));
    }
}

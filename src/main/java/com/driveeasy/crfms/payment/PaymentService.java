package com.driveeasy.crfms.payment;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.common.Money;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class PaymentService {
    private final PaymentGateway gateway;
    private final PaymentRepository payments;

    public PaymentService(PaymentGateway gateway, PaymentRepository payments) {
        this.gateway = gateway;
        this.payments = payments;
    }

    public Payment collectDeposit(Booking booking, BigDecimal amount, String method) {
        PaymentGateway.PaymentResult result = gateway.charge(amount, method);
        if (!result.success()) throw ApiException.badRequest(result.message());
        return record(booking, PaymentType.DEPOSIT, amount, method.toUpperCase(), result.reference());
    }

    /** Balance left after the deposit is used up; collected at the branch counter. */
    public Payment collectBalance(Booking booking, BigDecimal amount) {
        return record(booking, PaymentType.BALANCE, amount, "COUNTER", "CNT-" + booking.getId());
    }

    public Payment refund(Booking booking, BigDecimal amount) {
        return record(booking, PaymentType.REFUND, amount, "ORIGINAL_METHOD", "REF-" + booking.getId());
    }

    private Payment record(Booking booking, PaymentType type, BigDecimal amount, String method, String reference) {
        Payment p = new Payment();
        p.setBooking(booking);
        p.setType(type);
        p.setAmount(Money.round(amount));
        p.setMethod(method);
        p.setRefCode(reference);
        return payments.save(p);
    }
}

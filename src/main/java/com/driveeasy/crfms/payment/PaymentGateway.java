package com.driveeasy.crfms.payment;

import java.math.BigDecimal;

/** Dependency Inversion: PaymentService depends on this interface, so a real gateway can replace the simulation later. */
public interface PaymentGateway {
    record PaymentResult(boolean success, String reference, String message) {}

    PaymentResult charge(BigDecimal amount, String method);
}

package com.driveeasy.crfms.payment;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

/** Requirement 5: simulated payment. No money moves; every supported method succeeds and returns a fake reference. */
@Component
public class SimulatedPaymentGateway implements PaymentGateway {
    private static final Set<String> METHODS = Set.of("CARD", "EASYPAISA", "JAZZCASH", "CASH");

    @Override
    public PaymentResult charge(BigDecimal amount, String method) {
        if (method == null || !METHODS.contains(method.toUpperCase())) {
            return new PaymentResult(false, null, "Unsupported payment method. Use CARD, EASYPAISA, JAZZCASH or CASH.");
        }
        return new PaymentResult(true, "SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(), "Payment accepted (simulated)");
    }
}

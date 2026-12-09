package com.driveeasy.crfms.billing.calculators;

import com.driveeasy.crfms.billing.ChargeCalculator;
import com.driveeasy.crfms.billing.ChargeContext;
import com.driveeasy.crfms.billing.ChargeLine;
import com.driveeasy.crfms.common.Money;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

/** Late fine per started hour after the booked return time. */
@Component
@Order(4)
public class LateFineCalculator implements ChargeCalculator {
    @Override
    public List<ChargeLine> calculate(ChargeContext ctx) {
        if (!ctx.returnedAt().isAfter(ctx.booking().getEndAt())) return List.of();
        long minutes = Duration.between(ctx.booking().getEndAt(), ctx.returnedAt()).toMinutes();
        long hours = Math.max(1, (long) Math.ceil(minutes / 60.0));
        BigDecimal rate = ctx.category().getLateFeePerHour();
        if (rate.signum() <= 0) return List.of();
        return List.of(new ChargeLine("LATE_FINE", "Late return: " + hours + " hour(s) x " + rate.stripTrailingZeros().toPlainString(),
                Money.round(rate.multiply(BigDecimal.valueOf(hours)))));
    }
}

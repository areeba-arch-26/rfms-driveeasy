package com.driveeasy.crfms.billing.calculators;

import com.driveeasy.crfms.billing.ChargeCalculator;
import com.driveeasy.crfms.billing.ChargeContext;
import com.driveeasy.crfms.billing.ChargeLine;
import com.driveeasy.crfms.common.Money;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** Each category includes some free km per day. Kilometres above that are charged. */
@Component
@Order(6)
public class ExtraMileageCalculator implements ChargeCalculator {
    @Override
    public List<ChargeLine> calculate(ChargeContext ctx) {
        long driven = (long) ctx.returned().getOdometer() - ctx.pickup().getOdometer();
        long allowed = (long) ctx.category().getFreeKmPerDay() * ctx.billableDays();
        long extra = driven - allowed;
        BigDecimal rate = ctx.category().getExtraKmRate();
        if (extra <= 0 || rate.signum() <= 0) return List.of();
        return List.of(new ChargeLine("EXTRA_KM", "Extra mileage: " + extra + " km x " + rate.stripTrailingZeros().toPlainString()
                + " (driven " + driven + ", allowed " + allowed + ")", Money.round(rate.multiply(BigDecimal.valueOf(extra)))));
    }
}

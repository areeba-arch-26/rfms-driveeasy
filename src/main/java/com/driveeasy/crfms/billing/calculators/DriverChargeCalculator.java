package com.driveeasy.crfms.billing.calculators;

import com.driveeasy.crfms.billing.ChargeCalculator;
import com.driveeasy.crfms.billing.ChargeContext;
import com.driveeasy.crfms.billing.ChargeLine;
import com.driveeasy.crfms.common.Money;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@Order(2)
public class DriverChargeCalculator implements ChargeCalculator {
    @Override
    public List<ChargeLine> calculate(ChargeContext ctx) {
        if (!ctx.booking().isWithDriver()) return List.of();
        BigDecimal rate = ctx.category().getDriverDailyRate();
        BigDecimal amount = Money.round(rate.multiply(BigDecimal.valueOf(ctx.billableDays())));
        return List.of(new ChargeLine("DRIVER", "Driver charge: " + ctx.billableDays() + " day(s) x " + rate.stripTrailingZeros().toPlainString(), amount));
    }
}

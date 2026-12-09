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
@Order(1)
public class RentChargeCalculator implements ChargeCalculator {
    @Override
    public List<ChargeLine> calculate(ChargeContext ctx) {
        BigDecimal rate = ctx.category().getDailyRate();
        BigDecimal amount = Money.round(rate.multiply(BigDecimal.valueOf(ctx.billableDays())));
        return List.of(new ChargeLine("RENT", "Vehicle rent: " + ctx.billableDays() + " day(s) x " + rate.stripTrailingZeros().toPlainString(), amount));
    }
}

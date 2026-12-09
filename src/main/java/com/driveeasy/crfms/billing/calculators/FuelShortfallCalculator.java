package com.driveeasy.crfms.billing.calculators;

import com.driveeasy.crfms.billing.ChargeCalculator;
import com.driveeasy.crfms.billing.ChargeContext;
import com.driveeasy.crfms.billing.ChargeLine;
import com.driveeasy.crfms.common.Money;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Fuel shortfall: the customer pays for the fuel missing compared with the pickup level. */
@Component
@Order(5)
public class FuelShortfallCalculator implements ChargeCalculator {
    @Override
    public List<ChargeLine> calculate(ChargeContext ctx) {
        int missingPercent = ctx.pickup().getFuelLevelPercent() - ctx.returned().getFuelLevelPercent();
        if (missingPercent <= 0) return List.of();
        BigDecimal litres = BigDecimal.valueOf(missingPercent).multiply(BigDecimal.valueOf(ctx.booking().getVehicle().getTankCapacityLitres()))
                .divide(BigDecimal.valueOf(100), 1, RoundingMode.HALF_UP);
        BigDecimal price = ctx.category().getFuelPricePerLitre();
        return List.of(new ChargeLine("FUEL", "Fuel shortfall: " + litres.toPlainString() + " L x " + price.stripTrailingZeros().toPlainString(),
                Money.round(litres.multiply(price))));
    }
}

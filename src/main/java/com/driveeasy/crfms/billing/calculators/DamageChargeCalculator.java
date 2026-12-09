package com.driveeasy.crfms.billing.calculators;

import com.driveeasy.crfms.billing.ChargeCalculator;
import com.driveeasy.crfms.billing.ChargeContext;
import com.driveeasy.crfms.billing.ChargeLine;
import com.driveeasy.crfms.common.Money;
import com.driveeasy.crfms.inspection.DamageItem;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** One invoice line for every damage recorded in the return inspection. */
@Component
@Order(7)
public class DamageChargeCalculator implements ChargeCalculator {
    @Override
    public List<ChargeLine> calculate(ChargeContext ctx) {
        List<ChargeLine> lines = new ArrayList<>();
        for (DamageItem d : ctx.returned().getDamages()) {
            if (d.getCost() != null && d.getCost().signum() > 0) {
                lines.add(new ChargeLine("DAMAGE", "Damage: " + d.getDescription(), Money.round(d.getCost())));
            }
        }
        return lines;
    }
}

package com.driveeasy.crfms.billing.calculators;

import com.driveeasy.crfms.billing.ChargeCalculator;
import com.driveeasy.crfms.billing.ChargeContext;
import com.driveeasy.crfms.billing.ChargeLine;
import com.driveeasy.crfms.common.Money;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** Requirement 5: extra fee when the car is returned to a different branch than it was picked up from. */
@Component
@Order(3)
public class ReturnBranchFeeCalculator implements ChargeCalculator {
    @Override
    public List<ChargeLine> calculate(ChargeContext ctx) {
        boolean different = !ctx.returnBranch().getId().equals(ctx.booking().getPickupBranch().getId());
        BigDecimal fee = ctx.category().getDifferentBranchFee();
        if (!different || fee.signum() <= 0) return List.of();
        return List.of(new ChargeLine("BRANCH_FEE", "Different branch return fee (" + ctx.returnBranch().getName() + ")", Money.round(fee)));
    }
}

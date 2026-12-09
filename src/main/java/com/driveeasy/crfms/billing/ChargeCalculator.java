package com.driveeasy.crfms.billing;

import java.util.List;

/**
 * Strategy + Open/Closed + polymorphism: each kind of charge is one class with one rule.
 * BillingService works with this interface only. Adding "Toll Tax" later means adding one more
 * implementation; BillingService and the other calculators stay untouched.
 */
public interface ChargeCalculator {
    /** Returns the lines this rule adds to the invoice (an empty list when the rule does not apply). */
    List<ChargeLine> calculate(ChargeContext ctx);
}

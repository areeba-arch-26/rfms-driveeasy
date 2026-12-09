package com.driveeasy.crfms.booking.rules;

import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.user.Customer;
import com.driveeasy.crfms.user.VerificationStatus;
import org.springframework.stereotype.Component;

/** Requirement 3: only verified and not blacklisted customers may book. */
@Component
public class CustomerEligibilityRule implements BookingRule {
    @Override
    public void check(BookingContext ctx) {
        Customer c = ctx.customer();
        if (!c.isActive()) throw ApiException.forbidden("Your account is disabled");
        if (c.isBlacklistedCustomer()) throw ApiException.forbidden("Your account is blacklisted. Please contact a branch.");
        if (c.getVerificationStatus() != VerificationStatus.APPROVED) {
            throw ApiException.forbidden("Your CNIC and driving licence must be approved by branch staff before booking");
        }
    }
}

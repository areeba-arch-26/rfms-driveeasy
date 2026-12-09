package com.driveeasy.crfms.booking.rules;

import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.user.DocumentVerifier;
import org.springframework.stereotype.Component;

/** Requirement 3: under 21 or an expired licence cannot rent self-drive. */
@Component
public class SelfDriveEligibilityRule implements BookingRule {
    public static final int MINIMUM_SELF_DRIVE_AGE = 21;
    private final DocumentVerifier verifier;

    public SelfDriveEligibilityRule(DocumentVerifier verifier) { this.verifier = verifier; }

    @Override
    public void check(BookingContext ctx) {
        if (ctx.withDriver()) return;
        if (verifier.ageOn(ctx.customer().getDateOfBirth(), ctx.start().toLocalDate()) < MINIMUM_SELF_DRIVE_AGE) {
            throw ApiException.forbidden("Customers under 21 cannot rent self-drive. Please choose a vehicle with a driver.");
        }
        if (!verifier.isLicenseValidOn(ctx.customer().getLicenseExpiry(), ctx.end().toLocalDate())) {
            throw ApiException.forbidden("Your driving licence is expired (or expires before the return date). Self-drive is not allowed.");
        }
    }
}

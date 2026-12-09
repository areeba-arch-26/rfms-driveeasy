package com.driveeasy.crfms.booking.rules;

/**
 * Open/Closed: every booking rule is a small class. BookingService runs all rules it is given,
 * so a new rule (for example a maximum number of open bookings) never edits BookingService.
 */
public interface BookingRule {
    /** Throws ApiException when the rule is broken. */
    void check(BookingContext ctx);
}

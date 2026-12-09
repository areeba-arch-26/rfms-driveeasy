package com.driveeasy.crfms.booking.rules;

import com.driveeasy.crfms.common.ApiException;
import org.springframework.stereotype.Component;

@Component
public class DriverOnlyCategoryRule implements BookingRule {
    @Override
    public void check(BookingContext ctx) {
        if (ctx.vehicle().getCategory().isDriverOnly() && !ctx.withDriver()) {
            throw ApiException.badRequest(ctx.vehicle().getCategory().getName() + " vehicles can only be rented with a driver");
        }
    }
}

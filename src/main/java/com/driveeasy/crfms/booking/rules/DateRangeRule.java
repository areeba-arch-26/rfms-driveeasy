package com.driveeasy.crfms.booking.rules;

import com.driveeasy.crfms.common.ApiException;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;

@Component
public class DateRangeRule implements BookingRule {
    @Override
    public void check(BookingContext ctx) {
        if (!ctx.end().isAfter(ctx.start())) {
            throw ApiException.badRequest("The return date must be after the pickup date");
        }
        if (ctx.start().isBefore(LocalDateTime.now().minusMinutes(10))) {
            throw ApiException.badRequest("The pickup time is in the past");
        }
        if (Duration.between(ctx.start(), ctx.end()).toDays() > 30) {
            throw ApiException.badRequest("A single booking can be at most 30 days");
        }
    }
}

package com.driveeasy.crfms.booking;

import java.util.List;

public enum BookingStatus {
    CONFIRMED, AWAITING_AGREEMENT, PICKED_UP, COMPLETED, CANCELLED;

    /** Statuses that keep a vehicle busy for their dates. */
    public static final List<BookingStatus> ACTIVE = List.of(CONFIRMED, AWAITING_AGREEMENT, PICKED_UP);
}

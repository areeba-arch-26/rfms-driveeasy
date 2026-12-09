package com.driveeasy.crfms.booking;

import java.util.List;

public enum TripStatus {
    ASSIGNED, ON_TRIP, COMPLETED, CANCELLED;

    public static final List<TripStatus> ACTIVE = List.of(ASSIGNED, ON_TRIP);
}

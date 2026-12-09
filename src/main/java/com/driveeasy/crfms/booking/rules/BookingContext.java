package com.driveeasy.crfms.booking.rules;

import com.driveeasy.crfms.user.Customer;
import com.driveeasy.crfms.vehicle.Vehicle;

import java.time.LocalDateTime;

public record BookingContext(Customer customer, Vehicle vehicle, LocalDateTime start, LocalDateTime end, boolean withDriver) {}

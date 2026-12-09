package com.driveeasy.crfms.billing;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.inspection.Inspection;
import com.driveeasy.crfms.vehicle.VehicleCategory;

import java.time.LocalDateTime;

/** Everything a calculator may need to price a returned rental. */
public record ChargeContext(Booking booking, VehicleCategory category, Inspection pickup, Inspection returned,
                            LocalDateTime returnedAt, Branch returnBranch, long billableDays) {}

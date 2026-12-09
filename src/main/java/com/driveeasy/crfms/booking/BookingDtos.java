package com.driveeasy.crfms.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class BookingDtos {
    private BookingDtos() {}

    public record BookingRequest(@NotNull Long vehicleId, @NotNull LocalDateTime startAt, @NotNull LocalDateTime endAt,
                                 boolean withDriver, Long returnBranchId, @NotBlank String paymentMethod) {}

    public record BookingView(Long id, String status, Long vehicleId, String vehicleName, Long customerId, String customerName,
                              String customerPhone, Long pickupBranchId, String pickupBranch, Long returnBranchId,
                              String returnBranch, LocalDateTime startAt, LocalDateTime endAt, boolean withDriver,
                              String driverName, String tripStatus, BigDecimal estimatedRent, BigDecimal depositAmount,
                              BigDecimal differentBranchFee, LocalDateTime actualReturnAt, boolean agreementPending,
                              boolean agreementAccepted, boolean hasInvoice, boolean hasFeedback, long lateHours,
                              boolean canCancel, boolean needsDriver) {}
}

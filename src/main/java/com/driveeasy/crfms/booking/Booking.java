package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.common.BaseEntity;
import com.driveeasy.crfms.user.Customer;
import com.driveeasy.crfms.vehicle.Vehicle;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
@Getter
@Setter
@NoArgsConstructor
public class Booking extends BaseEntity {
    @ManyToOne(optional = false)
    private Customer customer;
    @ManyToOne(optional = false)
    private Vehicle vehicle;
    @ManyToOne(optional = false)
    private Branch pickupBranch;
    @ManyToOne(optional = false)
    private Branch returnBranch;

    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private boolean withDriver;

    @Enumerated(EnumType.STRING)
    private BookingStatus status = BookingStatus.CONFIRMED;

    private BigDecimal estimatedRent = BigDecimal.ZERO;
    private BigDecimal differentBranchFee = BigDecimal.ZERO;
    private BigDecimal depositAmount = BigDecimal.ZERO;

    private LocalDateTime pickedUpAt;
    private LocalDateTime actualReturnAt;
    private LocalDateTime cancelledAt;

    // flags so that each reminder is sent only once
    private boolean pickupReminderSent;
    private boolean returnReminderSent;
    private boolean lateNotified;

    public boolean isActive() { return BookingStatus.ACTIVE.contains(status); }
}

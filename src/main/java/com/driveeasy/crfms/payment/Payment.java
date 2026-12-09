package com.driveeasy.crfms.payment;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
public class Payment extends BaseEntity {
    @ManyToOne(optional = false)
    private Booking booking;
    @Enumerated(EnumType.STRING)
    private PaymentType type;
    private BigDecimal amount;
    private String method;
    private String refCode;
}

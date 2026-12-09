package com.driveeasy.crfms.feedback;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.common.BaseEntity;
import com.driveeasy.crfms.user.Customer;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "complaints")
@Getter
@Setter
@NoArgsConstructor
public class Complaint extends BaseEntity {
    @ManyToOne(optional = false)
    private Customer customer;
    @ManyToOne
    private Booking booking;
    private String subject;
    @Column(length = 2000)
    private String description;
    @Enumerated(EnumType.STRING)
    private ComplaintStatus status = ComplaintStatus.OPEN;
    @Column(length = 2000)
    private String resolution;
    private Long resolvedById;
    private LocalDateTime resolvedAt;
}

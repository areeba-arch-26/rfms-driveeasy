package com.driveeasy.crfms.feedback;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.common.BaseEntity;
import com.driveeasy.crfms.user.Customer;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "feedback")
@Getter
@Setter
@NoArgsConstructor
public class Feedback extends BaseEntity {
    @OneToOne(optional = false)
    private Booking booking;
    @ManyToOne(optional = false)
    private Customer customer;
    private int rating;
    @Column(length = 1000)
    private String commentText;
}

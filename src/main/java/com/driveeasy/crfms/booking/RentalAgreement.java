package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "rental_agreements")
@Getter
@Setter
@NoArgsConstructor
public class RentalAgreement extends BaseEntity {
    @OneToOne(optional = false)
    private Booking booking;
    @Column(length = 4000)
    private String terms;
    private boolean accepted;
    private LocalDateTime acceptedAt;
}

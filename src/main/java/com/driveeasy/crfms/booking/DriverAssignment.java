package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.common.BaseEntity;
import com.driveeasy.crfms.user.Driver;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "driver_assignments")
@Getter
@Setter
@NoArgsConstructor
public class DriverAssignment extends BaseEntity {
    @ManyToOne(optional = false)
    private Booking booking;
    @ManyToOne(optional = false)
    private Driver driver;
    @Enumerated(EnumType.STRING)
    private TripStatus tripStatus = TripStatus.ASSIGNED;
    private Long assignedById;
}

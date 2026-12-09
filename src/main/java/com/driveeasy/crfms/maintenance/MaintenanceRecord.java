package com.driveeasy.crfms.maintenance;

import com.driveeasy.crfms.common.BaseEntity;
import com.driveeasy.crfms.vehicle.Vehicle;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "maintenance_records")
@Getter
@Setter
@NoArgsConstructor
public class MaintenanceRecord extends BaseEntity {
    @ManyToOne(optional = false)
    private Vehicle vehicle;
    @Enumerated(EnumType.STRING)
    private MaintenanceType type = MaintenanceType.SERVICE;
    @Enumerated(EnumType.STRING)
    private MaintenanceStatus status = MaintenanceStatus.SCHEDULED;
    private LocalDate scheduledDate;
    private LocalDate completedDate;
    private Integer odometerAtService;
    private BigDecimal cost;
    @Column(length = 1000)
    private String notes;
}

package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** A vehicle category and all of its rental rates (requirement 2: admin manages categories and rates). */
@Entity
@Table(name = "vehicle_categories")
@Getter
@Setter
@NoArgsConstructor
public class VehicleCategory extends BaseEntity {
    @Column(nullable = false, unique = true)
    private String name;
    private String description;
    private BigDecimal dailyRate = BigDecimal.ZERO;
    private BigDecimal driverDailyRate = BigDecimal.ZERO;
    private BigDecimal lateFeePerHour = BigDecimal.ZERO;
    private Integer freeKmPerDay = 200;
    private BigDecimal extraKmRate = BigDecimal.ZERO;
    private BigDecimal depositAmount = BigDecimal.ZERO;
    private BigDecimal differentBranchFee = BigDecimal.ZERO;
    private BigDecimal fuelPricePerLitre = new BigDecimal("300");
    /** Luxury style categories can only be rented with a driver (Liskov: no fake self-drive). */
    private boolean driverOnly = false;
}

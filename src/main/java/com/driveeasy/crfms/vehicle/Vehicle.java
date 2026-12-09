package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "vehicles")
@Getter
@Setter
@NoArgsConstructor
public class Vehicle extends BaseEntity {
    @Column(nullable = false, unique = true)
    private String registrationNo;
    private String make;
    private String model;
    private Integer modelYear;
    @ManyToOne(optional = false)
    private VehicleCategory category;
    @ManyToOne(optional = false)
    private Branch branch;
    @Enumerated(EnumType.STRING)
    private Transmission transmission = Transmission.MANUAL;
    private String fuelType = "PETROL";
    @Enumerated(EnumType.STRING)
    private VehicleStatus status = VehicleStatus.AVAILABLE;
    private int odometer;
    private int fuelLevelPercent = 100;
    private int tankCapacityLitres = 40;
    private boolean active = true;

    // maintenance plan: service every N km and/or every N days
    private Integer serviceIntervalKm = 5000;
    private Integer serviceIntervalDays = 180;
    private Integer nextServiceKm;
    private LocalDate nextServiceDate;

    @ElementCollection
    @CollectionTable(name = "vehicle_photos", joinColumns = @JoinColumn(name = "vehicle_id"))
    @Column(name = "file_path")
    private List<String> photos = new ArrayList<>();

    public String displayName() {
        return make + " " + model + " (" + registrationNo + ")";
    }

    /** Sets the next service point from the current odometer and today's date. */
    public void resetServicePlan(LocalDate today) {
        nextServiceKm = (serviceIntervalKm == null || serviceIntervalKm <= 0) ? null : odometer + serviceIntervalKm;
        nextServiceDate = (serviceIntervalDays == null || serviceIntervalDays <= 0) ? null : today.plusDays(serviceIntervalDays);
    }

    public boolean isServiceDue(LocalDate today) {
        boolean byKm = nextServiceKm != null && odometer >= nextServiceKm - 500;
        boolean byDate = nextServiceDate != null && !nextServiceDate.isAfter(today.plusDays(7));
        return byKm || byDate;
    }
}

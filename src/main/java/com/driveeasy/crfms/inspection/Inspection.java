package com.driveeasy.crfms.inspection;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "inspections")
@Getter
@Setter
@NoArgsConstructor
public class Inspection extends BaseEntity {
    @ManyToOne(optional = false)
    private Booking booking;
    @Enumerated(EnumType.STRING)
    private InspectionType type;
    private int fuelLevelPercent;
    private int odometer;
    @Column(length = 1000)
    private String notes;
    private Long performedById;

    @ElementCollection
    @CollectionTable(name = "inspection_photos", joinColumns = @JoinColumn(name = "inspection_id"))
    @Column(name = "file_path")
    private List<String> photos = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "inspection_damages", joinColumns = @JoinColumn(name = "inspection_id"))
    private List<DamageItem> damages = new ArrayList<>();
}

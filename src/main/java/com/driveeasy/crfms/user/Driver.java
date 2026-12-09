package com.driveeasy.crfms.user;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@DiscriminatorValue("DRIVER")
@Getter
@Setter
@NoArgsConstructor
public class Driver extends User {
    private String drivingLicenseNo;
    private Integer experienceYears;

    @Override
    public Role getRole() { return Role.DRIVER; }
}

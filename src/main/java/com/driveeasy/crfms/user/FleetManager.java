package com.driveeasy.crfms.user;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.NoArgsConstructor;

@Entity
@DiscriminatorValue("FLEET_MANAGER")
@NoArgsConstructor
public class FleetManager extends User {
    @Override
    public Role getRole() { return Role.FLEET_MANAGER; }
}

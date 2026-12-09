package com.driveeasy.crfms.branch;

import com.driveeasy.crfms.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "branches")
@Getter
@Setter
@NoArgsConstructor
public class Branch extends BaseEntity {
    private String name;
    private String city;
    private String address;
    private String phone;
}

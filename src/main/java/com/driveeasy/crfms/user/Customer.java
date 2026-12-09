package com.driveeasy.crfms.user;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@DiscriminatorValue("CUSTOMER")
@Getter
@Setter
@NoArgsConstructor
public class Customer extends User {
    private String cnicNumber;
    private String licenseNumber;
    private LocalDate licenseExpiry;
    private LocalDate dateOfBirth;
    private String cnicImage;
    private String licenseImage;
    @Enumerated(EnumType.STRING)
    private VerificationStatus verificationStatus = VerificationStatus.NOT_SUBMITTED;
    private String rejectionReason;
    private Boolean blacklisted = false;
    private String blacklistReason;

    @Override
    public Role getRole() { return Role.CUSTOMER; }

    public boolean isBlacklistedCustomer() { return Boolean.TRUE.equals(blacklisted); }
}

package com.driveeasy.crfms.user;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.Period;

/** High cohesion: all CNIC / licence / age checks live here and nowhere else. */
@Component
public class DocumentVerifier {

    public String normalizeCnic(String cnic) {
        return cnic == null ? "" : cnic.replace("-", "").trim();
    }

    public boolean isValidCnic(String cnic) {
        return normalizeCnic(cnic).matches("^[0-9]{13}$");
    }

    public boolean isLicenseValidOn(LocalDate expiry, LocalDate day) {
        return expiry != null && !expiry.isBefore(day);
    }

    public int ageOn(LocalDate dateOfBirth, LocalDate day) {
        return dateOfBirth == null ? 0 : Period.between(dateOfBirth, day).getYears();
    }
}

package com.driveeasy.crfms.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public final class UserDtos {
    private UserDtos() {}

    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}

    public record SignupRequest(@NotBlank String name, @NotBlank @Email String email, String phone,
                                @NotBlank @Size(min = 6, message = "must be at least 6 characters") String password,
                                @NotNull LocalDate dateOfBirth) {}

    public record CreateUserRequest(@NotBlank String name, @NotBlank @Email String email, String phone,
                                    @NotBlank @Size(min = 6, message = "must be at least 6 characters") String password,
                                    @NotNull Role role, Long branchId, String drivingLicenseNo, Integer experienceYears) {}

    public record UpdateUserRequest(String name, String phone, Boolean active, Long branchId, String newPassword) {}

    public record UserView(Long id, String name, String email, String phone, String role, boolean active,
                           Long branchId, String branchName, String verificationStatus, boolean blacklisted) {
        public static UserView of(User u) {
            Long branchId = null;
            String branchName = null;
            String verification = null;
            boolean black = false;
            if (u instanceof BranchStaff s && s.getBranch() != null) {
                branchId = s.getBranch().getId();
                branchName = s.getBranch().getName();
            }
            if (u instanceof Customer c) {
                verification = c.getVerificationStatus() == null ? null : c.getVerificationStatus().name();
                black = c.isBlacklistedCustomer();
            }
            return new UserView(u.getId(), u.getName(), u.getEmail(), u.getPhone(), u.getRole().name(), u.isActive(),
                    branchId, branchName, verification, black);
        }
    }

    public record CustomerView(Long id, String name, String email, String phone, LocalDate dateOfBirth, Integer age,
                               String cnicNumber, String licenseNumber, LocalDate licenseExpiry, String cnicImage,
                               String licenseImage, String verificationStatus, String rejectionReason,
                               boolean blacklisted, String blacklistReason) {
        public static CustomerView of(Customer c, DocumentVerifier v) {
            return new CustomerView(c.getId(), c.getName(), c.getEmail(), c.getPhone(), c.getDateOfBirth(),
                    c.getDateOfBirth() == null ? null : v.ageOn(c.getDateOfBirth(), LocalDate.now()),
                    c.getCnicNumber(), c.getLicenseNumber(), c.getLicenseExpiry(), c.getCnicImage(), c.getLicenseImage(),
                    c.getVerificationStatus() == null ? null : c.getVerificationStatus().name(),
                    c.getRejectionReason(), c.isBlacklistedCustomer(), c.getBlacklistReason());
        }
    }

    public record ReasonRequest(@NotBlank String reason) {}
}

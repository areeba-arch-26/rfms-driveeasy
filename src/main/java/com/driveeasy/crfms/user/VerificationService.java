package com.driveeasy.crfms.user;

import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.storage.FileStorageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

/** Requirement 3: customers upload CNIC and licence, staff approve or reject, staff can blacklist. */
@Service
public class VerificationService {
    private final CustomerRepository customers;
    private final DocumentVerifier verifier;
    private final FileStorageService storage;
    private final NotificationService notifications;

    public VerificationService(CustomerRepository customers, DocumentVerifier verifier, FileStorageService storage,
                               NotificationService notifications) {
        this.customers = customers;
        this.verifier = verifier;
        this.storage = storage;
        this.notifications = notifications;
    }

    @Transactional
    public Customer submit(Long customerId, String cnic, String licenseNo, LocalDate licenseExpiry, LocalDate dateOfBirth,
                           MultipartFile cnicImage, MultipartFile licenseImage) {
        Customer c = get(customerId);
        if (!verifier.isValidCnic(cnic)) throw ApiException.badRequest("CNIC must have 13 digits");
        if (licenseNo == null || licenseNo.isBlank()) throw ApiException.badRequest("Driving licence number is required");
        if (licenseExpiry == null) throw ApiException.badRequest("Licence expiry date is required");
        boolean hasCnic = (cnicImage != null && !cnicImage.isEmpty()) || c.getCnicImage() != null;
        boolean hasLicense = (licenseImage != null && !licenseImage.isEmpty()) || c.getLicenseImage() != null;
        if (!hasCnic || !hasLicense) throw ApiException.badRequest("Upload photos of both your CNIC and your driving licence");

        c.setCnicNumber(verifier.normalizeCnic(cnic));
        c.setLicenseNumber(licenseNo.trim());
        c.setLicenseExpiry(licenseExpiry);
        if (dateOfBirth != null) c.setDateOfBirth(dateOfBirth);
        if (cnicImage != null && !cnicImage.isEmpty()) c.setCnicImage(storage.store(cnicImage, "documents"));
        if (licenseImage != null && !licenseImage.isEmpty()) c.setLicenseImage(storage.store(licenseImage, "documents"));
        c.setVerificationStatus(VerificationStatus.PENDING);
        c.setRejectionReason(null);
        customers.save(c);
        notifications.notifyAllBranchStaff("VERIFICATION_PENDING", c.getName() + " submitted documents for verification.");
        return c;
    }

    @Transactional
    public Customer approve(Long id) {
        Customer c = get(id);
        if (c.getVerificationStatus() != VerificationStatus.PENDING) throw ApiException.conflict("Only pending documents can be approved");
        c.setVerificationStatus(VerificationStatus.APPROVED);
        c.setRejectionReason(null);
        customers.save(c);
        String extra = verifier.isLicenseValidOn(c.getLicenseExpiry(), LocalDate.now()) ? "" : " Your licence is expired, so you can only book with a driver.";
        notifications.notifyUser(c, "VERIFICATION_APPROVED", "Your documents were approved. You can now book vehicles." + extra);
        return c;
    }

    @Transactional
    public Customer reject(Long id, String reason) {
        Customer c = get(id);
        if (c.getVerificationStatus() != VerificationStatus.PENDING) throw ApiException.conflict("Only pending documents can be rejected");
        c.setVerificationStatus(VerificationStatus.REJECTED);
        c.setRejectionReason(reason);
        customers.save(c);
        notifications.notifyUser(c, "VERIFICATION_REJECTED", "Your documents were rejected: " + reason + ". Please upload them again.");
        return c;
    }

    @Transactional
    public Customer blacklist(Long id, String reason) {
        Customer c = get(id);
        c.setBlacklisted(true);
        c.setBlacklistReason(reason);
        customers.save(c);
        notifications.notifyUser(c, "BLACKLISTED", "Your account was blacklisted: " + reason);
        return c;
    }

    @Transactional
    public Customer unblacklist(Long id) {
        Customer c = get(id);
        c.setBlacklisted(false);
        c.setBlacklistReason(null);
        return customers.save(c);
    }

    public List<Customer> list(VerificationStatus status) {
        return status == null ? customers.findAllByOrderByCreatedAtDesc() : customers.findByVerificationStatusOrderByCreatedAtAsc(status);
    }

    public Customer get(Long id) {
        return customers.findById(id).orElseThrow(() -> ApiException.notFound("Customer not found"));
    }
}

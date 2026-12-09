package com.driveeasy.crfms.user;

import com.driveeasy.crfms.user.UserDtos.CustomerView;
import com.driveeasy.crfms.user.UserDtos.ReasonRequest;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/customers")
public class VerificationController {
    private final VerificationService service;
    private final DocumentVerifier verifier;

    public VerificationController(VerificationService service, DocumentVerifier verifier) {
        this.service = service;
        this.verifier = verifier;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CUSTOMER')")
    public CustomerView me(@AuthenticationPrincipal AppUserDetails me) {
        return CustomerView.of(service.get(me.getId()), verifier);
    }

    @PostMapping(path = "/me/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CUSTOMER')")
    public CustomerView submit(@RequestParam String cnicNumber, @RequestParam String licenseNumber,
                               @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate licenseExpiry,
                               @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateOfBirth,
                               @RequestParam(required = false) MultipartFile cnicImage,
                               @RequestParam(required = false) MultipartFile licenseImage,
                               @AuthenticationPrincipal AppUserDetails me) {
        return CustomerView.of(service.submit(me.getId(), cnicNumber, licenseNumber, licenseExpiry, dateOfBirth, cnicImage, licenseImage), verifier);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('BRANCH_STAFF','ADMIN','FLEET_MANAGER')")
    public List<CustomerView> list(@RequestParam(required = false) VerificationStatus status) {
        return service.list(status).stream().map(c -> CustomerView.of(c, verifier)).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF','ADMIN','FLEET_MANAGER')")
    public CustomerView get(@PathVariable Long id) {
        return CustomerView.of(service.get(id), verifier);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF','ADMIN')")
    public CustomerView approve(@PathVariable Long id) {
        return CustomerView.of(service.approve(id), verifier);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF','ADMIN')")
    public CustomerView reject(@PathVariable Long id, @Valid @RequestBody ReasonRequest r) {
        return CustomerView.of(service.reject(id, r.reason()), verifier);
    }

    @PostMapping("/{id}/blacklist")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF','ADMIN')")
    public CustomerView blacklist(@PathVariable Long id, @Valid @RequestBody ReasonRequest r) {
        return CustomerView.of(service.blacklist(id, r.reason()), verifier);
    }

    @PostMapping("/{id}/unblacklist")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF','ADMIN')")
    public CustomerView unblacklist(@PathVariable Long id) {
        return CustomerView.of(service.unblacklist(id), verifier);
    }
}

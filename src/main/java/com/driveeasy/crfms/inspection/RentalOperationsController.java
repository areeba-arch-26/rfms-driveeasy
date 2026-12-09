package com.driveeasy.crfms.inspection;

import com.driveeasy.crfms.billing.InvoiceController.InvoiceView;
import com.driveeasy.crfms.booking.BookingDtos.BookingView;
import com.driveeasy.crfms.booking.BookingService;
import com.driveeasy.crfms.booking.BookingViewAssembler;
import com.driveeasy.crfms.booking.RentalAgreement;
import com.driveeasy.crfms.user.AppUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/rentals")
public class RentalOperationsController {
    public record PickupRequest(@Min(0) @Max(100) int fuelLevelPercent, @Min(0) int odometer, String notes) {}
    public record ReturnRequest(@Min(0) @Max(100) int fuelLevelPercent, @Min(0) int odometer, Long returnBranchId,
                                String notes, List<DamageItem> damages) {}
    public record ReturnResponse(BookingView booking, InvoiceView invoice) {}
    public record AgreementView(Long bookingId, String terms, boolean accepted, LocalDateTime acceptedAt) {}
    public record InspectionView(Long id, String type, int fuelLevelPercent, int odometer, String notes,
                                 List<String> photos, List<DamageItem> damages, LocalDateTime createdAt) {}

    private final RentalOperationsService service;
    private final BookingService bookingService;
    private final BookingViewAssembler assembler;

    public RentalOperationsController(RentalOperationsService service, BookingService bookingService, BookingViewAssembler assembler) {
        this.service = service;
        this.bookingService = bookingService;
        this.assembler = assembler;
    }

    @PostMapping(path = "/{id}/pickup", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('BRANCH_STAFF','FLEET_MANAGER','ADMIN')")
    public BookingView pickup(@PathVariable Long id, @Valid @RequestPart("data") PickupRequest data,
                              @RequestPart(value = "photos", required = false) List<MultipartFile> photos,
                              @AuthenticationPrincipal AppUserDetails me) {
        return assembler.view(service.recordPickup(id, data.fuelLevelPercent(), data.odometer(), data.notes(), photos, me));
    }

    @PostMapping(path = "/{id}/return", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('BRANCH_STAFF','FLEET_MANAGER','ADMIN')")
    public ReturnResponse returnVehicle(@PathVariable Long id, @Valid @RequestPart("data") ReturnRequest data,
                                        @RequestPart(value = "photos", required = false) List<MultipartFile> photos,
                                        @AuthenticationPrincipal AppUserDetails me) {
        RentalOperationsService.ReturnResult r = service.recordReturn(id, data.fuelLevelPercent(), data.odometer(),
                data.returnBranchId(), data.notes(), data.damages(), photos, me);
        return new ReturnResponse(assembler.view(r.booking()), InvoiceView.of(r.invoice()));
    }

    @PostMapping("/{id}/agreement/accept")
    @PreAuthorize("hasRole('CUSTOMER')")
    public BookingView accept(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails me) {
        return assembler.view(service.acceptAgreement(id, me));
    }

    @GetMapping("/{id}/agreement")
    public AgreementView agreement(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails me) {
        bookingService.getAuthorized(id, me);
        RentalAgreement a = service.agreementOf(id);
        return new AgreementView(id, a.getTerms(), a.isAccepted(), a.getAcceptedAt());
    }

    @GetMapping("/{id}/inspections")
    public List<InspectionView> inspections(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails me) {
        bookingService.getAuthorized(id, me);
        return service.inspectionsOf(id).stream().map(i -> new InspectionView(i.getId(), i.getType().name(), i.getFuelLevelPercent(),
                i.getOdometer(), i.getNotes(), List.copyOf(i.getPhotos()), List.copyOf(i.getDamages()), i.getCreatedAt())).toList();
    }
}

package com.driveeasy.crfms.inspection;

import com.driveeasy.crfms.billing.BillingService;
import com.driveeasy.crfms.billing.ChargeContext;
import com.driveeasy.crfms.billing.Invoice;
import com.driveeasy.crfms.booking.*;
import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.payment.PaymentService;
import com.driveeasy.crfms.storage.FileStorageService;
import com.driveeasy.crfms.user.AppUserDetails;
import com.driveeasy.crfms.user.Role;
import com.driveeasy.crfms.vehicle.Vehicle;
import com.driveeasy.crfms.vehicle.VehicleRepository;
import com.driveeasy.crfms.vehicle.VehicleStatusService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Requirements 7 and 8: pickup with condition photos and agreement, return inspection and billing. */
@Service
public class RentalOperationsService {
    private static final String TERMS = "1. The renter must hold a valid driving licence (or use the assigned driver).\n"
            + "2. The vehicle must be returned on time, at the agreed branch, with the same fuel level as at pickup.\n"
            + "3. Late return is charged per started hour. Extra kilometres above the free limit are charged.\n"
            + "4. The renter is responsible for any damage found at return, as recorded in the inspection photos.\n"
            + "5. The security deposit is used for the final bill and the remaining amount is refunded.\n"
            + "6. Smoking, illegal use and sub-renting are not allowed.";

    private final BookingRepository bookings;
    private final InspectionRepository inspections;
    private final RentalAgreementRepository agreements;
    private final VehicleRepository vehicles;
    private final VehicleStatusService vehicleStatus;
    private final BranchRepository branches;
    private final BillingService billing;
    private final PaymentService payments;
    private final FileStorageService storage;
    private final NotificationService notifications;
    private final DriverAssignmentRepository assignments;

    public RentalOperationsService(BookingRepository bookings, InspectionRepository inspections, RentalAgreementRepository agreements,
                                   VehicleRepository vehicles, VehicleStatusService vehicleStatus, BranchRepository branches,
                                   BillingService billing, PaymentService payments, FileStorageService storage,
                                   NotificationService notifications, DriverAssignmentRepository assignments) {
        this.bookings = bookings;
        this.inspections = inspections;
        this.agreements = agreements;
        this.vehicles = vehicles;
        this.vehicleStatus = vehicleStatus;
        this.branches = branches;
        this.billing = billing;
        this.payments = payments;
        this.storage = storage;
        this.notifications = notifications;
        this.assignments = assignments;
    }

    @Transactional
    public Booking recordPickup(Long bookingId, int fuelLevelPercent, int odometer, String notes,
                                List<MultipartFile> photos, AppUserDetails staff) {
        Booking b = find(bookingId);
        if (b.getStatus() != BookingStatus.CONFIRMED) throw ApiException.conflict("Only confirmed bookings can be picked up");
        requireBranch(staff, b.getPickupBranch().getId(), "This booking is picked up at " + b.getPickupBranch().getName());
        Vehicle v = b.getVehicle();
        if (odometer < v.getOdometer()) throw ApiException.badRequest("Odometer cannot be lower than the vehicle's last reading (" + v.getOdometer() + ")");
        List<String> files = storage.storeAll(photos, "inspections");
        if (files.isEmpty()) throw ApiException.badRequest("Upload at least one condition photo");

        Inspection i = new Inspection();
        i.setBooking(b);
        i.setType(InspectionType.PICKUP);
        i.setFuelLevelPercent(fuelLevelPercent);
        i.setOdometer(odometer);
        i.setNotes(notes);
        i.setPerformedById(staff.getId());
        i.getPhotos().addAll(files);
        inspections.save(i);

        v.setOdometer(odometer);
        v.setFuelLevelPercent(fuelLevelPercent);

        RentalAgreement a = agreements.findByBookingId(bookingId).orElseGet(RentalAgreement::new);
        a.setBooking(b);
        a.setTerms(TERMS);
        a.setAccepted(false);
        agreements.save(a);

        b.setStatus(BookingStatus.AWAITING_AGREEMENT);
        bookings.save(b);
        vehicleStatus.refresh(v);
        notifications.notifyUser(b.getCustomer(), "AGREEMENT_PENDING", "Please open booking #" + b.getId() + " and accept the rental agreement to start your rental.");
        return b;
    }

    @Transactional
    public Booking acceptAgreement(Long bookingId, AppUserDetails customer) {
        Booking b = find(bookingId);
        if (!b.getCustomer().getId().equals(customer.getId())) throw ApiException.forbidden("This is not your booking");
        if (b.getStatus() != BookingStatus.AWAITING_AGREEMENT) throw ApiException.conflict("There is no agreement waiting for you");
        RentalAgreement a = agreements.findByBookingId(bookingId).orElseThrow(() -> ApiException.notFound("Agreement not found"));
        a.setAccepted(true);
        a.setAcceptedAt(LocalDateTime.now());
        agreements.save(a);
        b.setStatus(BookingStatus.PICKED_UP);
        b.setPickedUpAt(LocalDateTime.now());
        bookings.save(b);
        vehicleStatus.refresh(b.getVehicle());
        notifications.notifyUser(b.getCustomer(), "RENTAL_STARTED", "Your rental has started. Please return " + b.getVehicle().displayName() + " by "
                + b.getEndAt().toString().replace('T', ' ') + " at " + b.getReturnBranch().getName() + ".");
        return b;
    }

    public record ReturnResult(Booking booking, Invoice invoice) {}

    @Transactional
    public ReturnResult recordReturn(Long bookingId, int fuelLevelPercent, int odometer, Long returnBranchId, String notes,
                                     List<DamageItem> damages, List<MultipartFile> photos, AppUserDetails staff) {
        Booking b = find(bookingId);
        if (b.getStatus() != BookingStatus.PICKED_UP) throw ApiException.conflict("Only rentals that are on the road can be returned");
        Long branchId = returnBranchId != null ? returnBranchId : staff.getBranchId();
        if (branchId == null) throw ApiException.badRequest("Choose the branch where the vehicle is returned");
        requireBranch(staff, branchId, "You can only record returns at your own branch");
        Branch returnBranch = branches.findById(branchId).orElseThrow(() -> ApiException.badRequest("Branch not found"));
        Inspection pickup = inspections.findFirstByBookingIdAndType(bookingId, InspectionType.PICKUP)
                .orElseThrow(() -> ApiException.conflict("No pickup inspection found for this booking"));
        if (odometer < pickup.getOdometer()) throw ApiException.badRequest("Return odometer cannot be lower than the pickup odometer (" + pickup.getOdometer() + ")");

        Inspection ret = new Inspection();
        ret.setBooking(b);
        ret.setType(InspectionType.RETURN);
        ret.setFuelLevelPercent(fuelLevelPercent);
        ret.setOdometer(odometer);
        ret.setNotes(notes);
        ret.setPerformedById(staff.getId());
        ret.getPhotos().addAll(storage.storeAll(photos, "inspections"));
        if (damages != null) {
            for (DamageItem d : damages) {
                if (d.getDescription() != null && !d.getDescription().isBlank()) {
                    if (d.getCost() == null || d.getCost().signum() < 0) d.setCost(BigDecimal.ZERO);
                    ret.getDamages().add(d);
                }
            }
        }
        inspections.save(ret);

        LocalDateTime now = LocalDateTime.now();
        Vehicle v = b.getVehicle();
        long days = billing.billableDays(b.getStartAt(), b.getEndAt());
        Invoice invoice = billing.generateInvoice(new ChargeContext(b, v.getCategory(), pickup, ret, now, returnBranch, days));

        if (invoice.getRefundAmount().signum() > 0) payments.refund(b, invoice.getRefundAmount());
        if (invoice.getBalanceDue().signum() > 0) payments.collectBalance(b, invoice.getBalanceDue());

        b.setStatus(BookingStatus.COMPLETED);
        b.setActualReturnAt(now);
        bookings.save(b);

        v.setOdometer(odometer);
        v.setFuelLevelPercent(fuelLevelPercent);
        v.setBranch(returnBranch);
        vehicles.save(v);
        vehicleStatus.refresh(v);

        assignments.findFirstByBookingIdAndTripStatusIn(bookingId, TripStatus.ACTIVE).ifPresent(a -> {
            a.setTripStatus(TripStatus.COMPLETED);
            assignments.save(a);
        });

        String money = invoice.getRefundAmount().signum() > 0 ? "Refund: " + invoice.getRefundAmount() : "Balance paid: " + invoice.getBalanceDue();
        notifications.notifyUser(b.getCustomer(), "INVOICE_READY", "Rental #" + b.getId() + " completed. Total bill " + invoice.getSubtotal() + ". " + money + ". Your invoice is ready.");
        return new ReturnResult(b, invoice);
    }

    public RentalAgreement agreementOf(Long bookingId) {
        return agreements.findByBookingId(bookingId).orElseThrow(() -> ApiException.notFound("No agreement for this booking yet"));
    }

    public List<Inspection> inspectionsOf(Long bookingId) {
        return inspections.findByBookingIdOrderByCreatedAtAsc(bookingId);
    }

    private Booking find(Long id) {
        return bookings.findById(id).orElseThrow(() -> ApiException.notFound("Booking not found"));
    }

    /** Branch staff can only work on their own branch; managers and admins can work anywhere. */
    private void requireBranch(AppUserDetails staff, Long branchId, String message) {
        if (staff.getRole() == Role.BRANCH_STAFF && !branchId.equals(staff.getBranchId())) throw ApiException.forbidden(message);
    }
}

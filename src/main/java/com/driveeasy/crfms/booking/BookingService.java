package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.billing.BillingService;
import com.driveeasy.crfms.booking.BookingDtos.BookingRequest;
import com.driveeasy.crfms.booking.rules.BookingContext;
import com.driveeasy.crfms.booking.rules.BookingRule;
import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.common.Money;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.payment.PaymentService;
import com.driveeasy.crfms.user.AppUserDetails;
import com.driveeasy.crfms.user.Customer;
import com.driveeasy.crfms.user.CustomerRepository;
import com.driveeasy.crfms.user.Role;
import com.driveeasy.crfms.vehicle.Vehicle;
import com.driveeasy.crfms.vehicle.VehicleCategory;
import com.driveeasy.crfms.vehicle.VehicleRepository;
import com.driveeasy.crfms.vehicle.VehicleStatusService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Requirement 5: book (self-drive or with driver), pay the deposit, cancel. It coordinates other classes
 * and holds no pricing, payment or messaging logic of its own (single responsibility).
 */
@Service
public class BookingService {
    private final BookingRepository bookings;
    private final VehicleRepository vehicles;
    private final CustomerRepository customers;
    private final BranchRepository branches;
    private final List<BookingRule> rules;
    private final AvailabilityService availability;
    private final BillingService billing;
    private final PaymentService payments;
    private final VehicleStatusService vehicleStatus;
    private final NotificationService notifications;
    private final DriverAssignmentRepository assignments;

    public BookingService(BookingRepository bookings, VehicleRepository vehicles, CustomerRepository customers,
                          BranchRepository branches, List<BookingRule> rules, AvailabilityService availability,
                          BillingService billing, PaymentService payments, VehicleStatusService vehicleStatus,
                          NotificationService notifications, DriverAssignmentRepository assignments) {
        this.bookings = bookings;
        this.vehicles = vehicles;
        this.customers = customers;
        this.branches = branches;
        this.rules = rules;
        this.availability = availability;
        this.billing = billing;
        this.payments = payments;
        this.vehicleStatus = vehicleStatus;
        this.notifications = notifications;
        this.assignments = assignments;
    }

    @Transactional
    public Booking create(Long customerId, BookingRequest r) {
        Customer customer = customers.findById(customerId).orElseThrow(() -> ApiException.notFound("Customer not found"));
        // Lock the vehicle row first: a second customer booking the same car waits here and then sees the first booking.
        Vehicle vehicle = vehicles.lockById(r.vehicleId()).filter(Vehicle::isActive)
                .orElseThrow(() -> ApiException.notFound("Vehicle not found"));

        BookingContext ctx = new BookingContext(customer, vehicle, r.startAt(), r.endAt(), r.withDriver());
        for (BookingRule rule : rules) {
            rule.check(ctx);
        }
        if (!availability.isAvailable(vehicle.getId(), r.startAt(), r.endAt())) {
            throw ApiException.conflict("This vehicle is not available for the selected dates. It may have just been booked.");
        }

        Branch pickup = vehicle.getBranch();
        Branch returnBranch = r.returnBranchId() == null ? pickup
                : branches.findById(r.returnBranchId()).orElseThrow(() -> ApiException.badRequest("Return branch not found"));
        boolean differentBranch = !returnBranch.getId().equals(pickup.getId());
        VehicleCategory category = vehicle.getCategory();

        Booking b = new Booking();
        b.setCustomer(customer);
        b.setVehicle(vehicle);
        b.setPickupBranch(pickup);
        b.setReturnBranch(returnBranch);
        b.setStartAt(r.startAt());
        b.setEndAt(r.endAt());
        b.setWithDriver(r.withDriver());
        b.setEstimatedRent(billing.estimateRent(category, r.startAt(), r.endAt(), r.withDriver(), differentBranch));
        b.setDifferentBranchFee(differentBranch ? category.getDifferentBranchFee() : BigDecimal.ZERO);
        b.setDepositAmount(category.getDepositAmount());
        b.setStatus(BookingStatus.CONFIRMED);
        bookings.save(b);

        payments.collectDeposit(b, b.getDepositAmount(), r.paymentMethod());
        vehicleStatus.refresh(vehicle);

        notifications.notifyUser(customer, "BOOKING_CONFIRMED", "Booking #" + b.getId() + " confirmed: " + vehicle.displayName()
                + " from " + fmt(b.getStartAt()) + " to " + fmt(b.getEndAt()) + ". Deposit paid: " + b.getDepositAmount());
        notifications.notifyBranchStaff(pickup.getId(), "NEW_BOOKING", "New booking #" + b.getId() + " for " + vehicle.displayName()
                + " starting " + fmt(b.getStartAt()));
        if (b.isWithDriver()) {
            notifications.notifyManagers("DRIVER_NEEDED", "Booking #" + b.getId() + " needs a driver (" + fmt(b.getStartAt()) + ")", "DRV-" + b.getId());
        }
        return b;
    }

    @Transactional
    public Booking cancel(Long id, AppUserDetails me) {
        Booking b = getAuthorized(id, me);
        if (b.getStatus() != BookingStatus.CONFIRMED) {
            throw ApiException.conflict("Only confirmed bookings that have not been picked up can be cancelled");
        }
        // Full refund when cancelled more than 24 hours before pickup, otherwise 20% of the deposit is kept.
        boolean early = LocalDateTime.now().isBefore(b.getStartAt().minusHours(24));
        BigDecimal refund = early ? b.getDepositAmount() : Money.round(b.getDepositAmount().multiply(new BigDecimal("0.80")));
        b.setStatus(BookingStatus.CANCELLED);
        b.setCancelledAt(LocalDateTime.now());
        bookings.save(b);
        assignments.findFirstByBookingIdAndTripStatusIn(b.getId(), TripStatus.ACTIVE).ifPresent(a -> {
            a.setTripStatus(TripStatus.CANCELLED);
            assignments.save(a);
        });
        payments.refund(b, refund);
        vehicleStatus.refresh(b.getVehicle());
        notifications.notifyUser(b.getCustomer(), "BOOKING_CANCELLED", "Booking #" + b.getId() + " was cancelled. Refund: " + refund
                + (early ? "" : " (20% of the deposit is kept because it was cancelled less than 24 hours before pickup)"));
        return b;
    }

    public Booking getAuthorized(Long id, AppUserDetails me) {
        Booking b = bookings.findById(id).orElseThrow(() -> ApiException.notFound("Booking not found"));
        if (me.getRole() == Role.CUSTOMER && !b.getCustomer().getId().equals(me.getId())) {
            throw ApiException.forbidden("This is not your booking");
        }
        if (me.getRole() == Role.DRIVER) {
            boolean assigned = assignments.findFirstByBookingIdAndTripStatusIn(id, List.of(TripStatus.ASSIGNED, TripStatus.ON_TRIP, TripStatus.COMPLETED))
                    .map(a -> a.getDriver().getId().equals(me.getId())).orElse(false);
            if (!assigned) throw ApiException.forbidden("This is not your trip");
        }
        return b;
    }

    public List<Booking> listForCustomer(Long customerId) {
        return bookings.findByCustomerIdOrderByStartAtDesc(customerId);
    }

    public List<Booking> listForStaff(BookingStatus status, Long branchId, boolean needsDriver) {
        return bookings.findAllByOrderByStartAtDesc().stream()
                .filter(b -> status == null || b.getStatus() == status)
                .filter(b -> branchId == null || b.getPickupBranch().getId().equals(branchId) || b.getReturnBranch().getId().equals(branchId))
                .filter(b -> !needsDriver || (b.isWithDriver() && b.isActive() && b.getStatus() != BookingStatus.PICKED_UP
                        && !assignments.existsByBookingIdAndTripStatusIn(b.getId(), List.of(TripStatus.ASSIGNED, TripStatus.ON_TRIP))))
                .toList();
    }

    private String fmt(LocalDateTime t) {
        return t.toString().replace('T', ' ');
    }
}

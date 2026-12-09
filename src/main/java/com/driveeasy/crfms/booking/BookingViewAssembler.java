package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.billing.InvoiceRepository;
import com.driveeasy.crfms.booking.BookingDtos.BookingView;
import com.driveeasy.crfms.feedback.FeedbackRepository;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Builds the JSON view of a booking. It only reads; no business rule lives here. */
@Component
public class BookingViewAssembler {
    private final DriverAssignmentRepository assignments;
    private final RentalAgreementRepository agreements;
    private final InvoiceRepository invoices;
    private final FeedbackRepository feedbacks;

    public BookingViewAssembler(DriverAssignmentRepository assignments, RentalAgreementRepository agreements,
                                InvoiceRepository invoices, FeedbackRepository feedbacks) {
        this.assignments = assignments;
        this.agreements = agreements;
        this.invoices = invoices;
        this.feedbacks = feedbacks;
    }

    public BookingView view(Booking b) {
        Optional<DriverAssignment> trip = assignments.findFirstByBookingIdAndTripStatusIn(b.getId(),
                List.of(TripStatus.ASSIGNED, TripStatus.ON_TRIP, TripStatus.COMPLETED));
        Optional<RentalAgreement> agreement = agreements.findByBookingId(b.getId());
        long lateHours = 0;
        if (b.getStatus() == BookingStatus.PICKED_UP && LocalDateTime.now().isAfter(b.getEndAt())) {
            lateHours = Math.max(1, (long) Math.ceil(Duration.between(b.getEndAt(), LocalDateTime.now()).toMinutes() / 60.0));
        }
        boolean needsDriver = b.isWithDriver() && b.isActive() && b.getStatus() != BookingStatus.PICKED_UP && trip.isEmpty();
        return new BookingView(b.getId(), b.getStatus().name(), b.getVehicle().getId(), b.getVehicle().displayName(),
                b.getCustomer().getId(), b.getCustomer().getName(), b.getCustomer().getPhone(),
                b.getPickupBranch().getId(), b.getPickupBranch().getName(), b.getReturnBranch().getId(), b.getReturnBranch().getName(),
                b.getStartAt(), b.getEndAt(), b.isWithDriver(),
                trip.map(t -> t.getDriver().getName()).orElse(null), trip.map(t -> t.getTripStatus().name()).orElse(null),
                b.getEstimatedRent(), b.getDepositAmount(), b.getDifferentBranchFee(), b.getActualReturnAt(),
                agreement.isPresent() && !agreement.get().isAccepted(), agreement.map(RentalAgreement::isAccepted).orElse(false),
                invoices.existsByBookingId(b.getId()), feedbacks.existsByBookingId(b.getId()), lateHours,
                b.getStatus() == BookingStatus.CONFIRMED, needsDriver);
    }

    public List<BookingView> views(List<Booking> list) {
        return list.stream().map(this::view).toList();
    }
}

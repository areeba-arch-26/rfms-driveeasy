package com.driveeasy.crfms.feedback;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.booking.BookingRepository;
import com.driveeasy.crfms.booking.BookingStatus;
import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.user.AppUserDetails;
import com.driveeasy.crfms.user.CustomerRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/** Requirement 11: customers rate rentals and file complaints; staff resolve the complaints. */
@RestController
@RequestMapping("/api")
public class FeedbackController {
    public record FeedbackRequest(@NotNull Long bookingId, @Min(1) @Max(5) int rating, String comment) {}
    public record FeedbackView(Long id, Long bookingId, String customerName, String vehicle, int rating, String comment, LocalDateTime createdAt) {
        static FeedbackView of(Feedback f) {
            return new FeedbackView(f.getId(), f.getBooking().getId(), f.getCustomer().getName(),
                    f.getBooking().getVehicle().displayName(), f.getRating(), f.getCommentText(), f.getCreatedAt());
        }
    }
    public record ComplaintRequest(@NotBlank String subject, @NotBlank String description, Long bookingId) {}
    public record ResolveRequest(@NotBlank String resolution) {}
    public record ComplaintView(Long id, String customerName, Long bookingId, String subject, String description, String status,
                                String resolution, LocalDateTime createdAt, LocalDateTime resolvedAt) {
        static ComplaintView of(Complaint c) {
            return new ComplaintView(c.getId(), c.getCustomer().getName(), c.getBooking() == null ? null : c.getBooking().getId(),
                    c.getSubject(), c.getDescription(), c.getStatus().name(), c.getResolution(), c.getCreatedAt(), c.getResolvedAt());
        }
    }

    private final FeedbackRepository feedbacks;
    private final ComplaintRepository complaints;
    private final BookingRepository bookings;
    private final CustomerRepository customers;
    private final NotificationService notifications;

    public FeedbackController(FeedbackRepository feedbacks, ComplaintRepository complaints, BookingRepository bookings,
                              CustomerRepository customers, NotificationService notifications) {
        this.feedbacks = feedbacks;
        this.complaints = complaints;
        this.bookings = bookings;
        this.customers = customers;
        this.notifications = notifications;
    }

    @PostMapping("/feedback")
    @PreAuthorize("hasRole('CUSTOMER')")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public FeedbackView rate(@Valid @RequestBody FeedbackRequest r, @AuthenticationPrincipal AppUserDetails me) {
        Booking b = bookings.findById(r.bookingId()).orElseThrow(() -> ApiException.notFound("Booking not found"));
        if (!b.getCustomer().getId().equals(me.getId())) throw ApiException.forbidden("This is not your booking");
        if (b.getStatus() != BookingStatus.COMPLETED) throw ApiException.conflict("You can rate a rental after it is completed");
        if (feedbacks.existsByBookingId(b.getId())) throw ApiException.conflict("You already rated this rental");
        Feedback f = new Feedback();
        f.setBooking(b);
        f.setCustomer(b.getCustomer());
        f.setRating(r.rating());
        f.setCommentText(r.comment());
        return FeedbackView.of(feedbacks.save(f));
    }

    @GetMapping("/feedback/mine")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<FeedbackView> myFeedback(@AuthenticationPrincipal AppUserDetails me) {
        return feedbacks.findByCustomerIdOrderByCreatedAtDesc(me.getId()).stream().map(FeedbackView::of).toList();
    }

    @GetMapping("/feedback")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF','FLEET_MANAGER','ADMIN')")
    public List<FeedbackView> allFeedback() {
        return feedbacks.findAllByOrderByCreatedAtDesc().stream().map(FeedbackView::of).toList();
    }

    @PostMapping("/complaints")
    @PreAuthorize("hasRole('CUSTOMER')")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ComplaintView file(@Valid @RequestBody ComplaintRequest r, @AuthenticationPrincipal AppUserDetails me) {
        Complaint c = new Complaint();
        c.setCustomer(customers.findById(me.getId()).orElseThrow());
        c.setSubject(r.subject());
        c.setDescription(r.description());
        if (r.bookingId() != null) {
            Booking b = bookings.findById(r.bookingId()).orElseThrow(() -> ApiException.notFound("Booking not found"));
            if (!b.getCustomer().getId().equals(me.getId())) throw ApiException.forbidden("This is not your booking");
            c.setBooking(b);
        }
        complaints.save(c);
        notifications.notifyManagers("COMPLAINT", "New complaint from " + c.getCustomer().getName() + ": " + c.getSubject(), null);
        return ComplaintView.of(c);
    }

    @GetMapping("/complaints/mine")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<ComplaintView> myComplaints(@AuthenticationPrincipal AppUserDetails me) {
        return complaints.findByCustomerIdOrderByCreatedAtDesc(me.getId()).stream().map(ComplaintView::of).toList();
    }

    @GetMapping("/complaints")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF','FLEET_MANAGER','ADMIN')")
    public List<ComplaintView> allComplaints() {
        return complaints.findAllByOrderByCreatedAtDesc().stream().map(ComplaintView::of).toList();
    }

    @PostMapping("/complaints/{id}/resolve")
    @PreAuthorize("hasAnyRole('BRANCH_STAFF','FLEET_MANAGER','ADMIN')")
    @Transactional
    public ComplaintView resolve(@PathVariable Long id, @Valid @RequestBody ResolveRequest r, @AuthenticationPrincipal AppUserDetails me) {
        Complaint c = complaints.findById(id).orElseThrow(() -> ApiException.notFound("Complaint not found"));
        if (c.getStatus() == ComplaintStatus.RESOLVED) throw ApiException.conflict("Already resolved");
        c.setStatus(ComplaintStatus.RESOLVED);
        c.setResolution(r.resolution());
        c.setResolvedById(me.getId());
        c.setResolvedAt(LocalDateTime.now());
        complaints.save(c);
        notifications.notifyUser(c.getCustomer(), "COMPLAINT_RESOLVED", "Your complaint \"" + c.getSubject() + "\" was resolved: " + r.resolution());
        return ComplaintView.of(c);
    }
}

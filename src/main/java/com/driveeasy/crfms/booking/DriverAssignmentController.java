package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.user.AppUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/driver-assignments")
public class DriverAssignmentController {
    public record AssignRequest(@NotNull Long bookingId, @NotNull Long driverId) {}
    public record StatusRequest(@NotNull TripStatus status) {}
    public record DriverView(Long id, String name, String phone, Integer experienceYears) {}
    public record TripView(Long id, Long bookingId, String status, String customerName, String customerPhone,
                           String vehicle, String pickupLocation, String dropoffLocation,
                           LocalDateTime startAt, LocalDateTime endAt) {
        static TripView of(DriverAssignment a) {
            Booking b = a.getBooking();
            return new TripView(a.getId(), b.getId(), a.getTripStatus().name(), b.getCustomer().getName(),
                    b.getCustomer().getPhone(), b.getVehicle().displayName(),
                    b.getPickupBranch().getName() + ", " + b.getPickupBranch().getCity(),
                    b.getReturnBranch().getName() + ", " + b.getReturnBranch().getCity(), b.getStartAt(), b.getEndAt());
        }
    }

    private final DriverAssignmentService service;

    public DriverAssignmentController(DriverAssignmentService service) { this.service = service; }

    @GetMapping("/available")
    @PreAuthorize("hasAnyRole('FLEET_MANAGER','ADMIN')")
    public List<DriverView> available(@RequestParam Long bookingId) {
        return service.availableDrivers(bookingId).stream()
                .map(d -> new DriverView(d.getId(), d.getName(), d.getPhone(), d.getExperienceYears())).toList();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('FLEET_MANAGER','ADMIN')")
    public TripView assign(@Valid @RequestBody AssignRequest r, @AuthenticationPrincipal AppUserDetails me) {
        return TripView.of(service.assign(r.bookingId(), r.driverId(), me.getId()));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('DRIVER')")
    public List<TripView> mine(@AuthenticationPrincipal AppUserDetails me) {
        return service.tripsOf(me.getId()).stream().map(TripView::of).toList();
    }

    @PostMapping("/{id}/status")
    @PreAuthorize("hasRole('DRIVER')")
    public TripView status(@PathVariable Long id, @Valid @RequestBody StatusRequest r, @AuthenticationPrincipal AppUserDetails me) {
        if (r.status() == null) throw ApiException.badRequest("Status is required");
        return TripView.of(service.updateStatus(id, me.getId(), r.status()));
    }
}

package com.driveeasy.crfms.booking;

import com.driveeasy.crfms.booking.BookingDtos.BookingRequest;
import com.driveeasy.crfms.booking.BookingDtos.BookingView;
import com.driveeasy.crfms.user.AppUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService service;
    private final BookingViewAssembler assembler;

    public BookingController(BookingService service, BookingViewAssembler assembler) {
        this.service = service;
        this.assembler = assembler;
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingView create(@Valid @RequestBody BookingRequest r, @AuthenticationPrincipal AppUserDetails me) {
        return assembler.view(service.create(me.getId(), r));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<BookingView> mine(@AuthenticationPrincipal AppUserDetails me) {
        return assembler.views(service.listForCustomer(me.getId()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('BRANCH_STAFF','FLEET_MANAGER','ADMIN')")
    public List<BookingView> list(@RequestParam(required = false) BookingStatus status,
                                  @RequestParam(required = false) Long branchId,
                                  @RequestParam(defaultValue = "false") boolean needsDriver) {
        return assembler.views(service.listForStaff(status, branchId, needsDriver));
    }

    @GetMapping("/{id}")
    public BookingView get(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails me) {
        return assembler.view(service.getAuthorized(id, me));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('CUSTOMER','BRANCH_STAFF','ADMIN')")
    public BookingView cancel(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails me) {
        return assembler.view(service.cancel(id, me));
    }
}

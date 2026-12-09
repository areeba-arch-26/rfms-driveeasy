package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.billing.BillingService;
import com.driveeasy.crfms.booking.AvailabilityService;
import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.vehicle.VehicleDtos.AvailableVehicleView;
import com.driveeasy.crfms.vehicle.VehicleDtos.SearchCriteria;
import com.driveeasy.crfms.vehicle.VehicleDtos.VehicleView;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** Requirement 5 (search): filter by city, branch, category, price, transmission and live availability for the dates. */
@Service
public class VehicleSearchService {
    private final VehicleRepository vehicles;
    private final AvailabilityService availability;
    private final BillingService billing;

    public VehicleSearchService(VehicleRepository vehicles, AvailabilityService availability, BillingService billing) {
        this.vehicles = vehicles;
        this.availability = availability;
        this.billing = billing;
    }

    public List<AvailableVehicleView> search(SearchCriteria c) {
        if (c.from() == null || c.to() == null || !c.to().isAfter(c.from())) {
            throw ApiException.badRequest("Choose a pickup date and a later return date");
        }
        Set<Long> unavailable = availability.unavailableVehicleIds(c.from(), c.to());
        long days = billing.billableDays(c.from(), c.to());
        return vehicles.findByActiveTrueOrderByRegistrationNoAsc().stream()
                .filter(v -> !unavailable.contains(v.getId()))
                .filter(v -> c.city() == null || c.city().isBlank() || v.getBranch().getCity().equalsIgnoreCase(c.city().trim()))
                .filter(v -> c.branchId() == null || v.getBranch().getId().equals(c.branchId()))
                .filter(v -> c.categoryId() == null || v.getCategory().getId().equals(c.categoryId()))
                .filter(v -> c.transmission() == null || v.getTransmission() == c.transmission())
                .filter(v -> c.maxPrice() == null || v.getCategory().getDailyRate().compareTo(c.maxPrice()) <= 0)
                .map(v -> {
                    boolean withDriver = c.withDriver() || v.getCategory().isDriverOnly();
                    BigDecimal total = billing.estimateRent(v.getCategory(), c.from(), c.to(), withDriver, false);
                    return new AvailableVehicleView(VehicleView.of(v), days, total, v.getCategory().getDepositAmount());
                })
                .toList();
    }
}

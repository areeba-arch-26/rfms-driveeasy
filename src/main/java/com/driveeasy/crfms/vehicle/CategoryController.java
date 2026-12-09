package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.vehicle.VehicleDtos.CategoryRequest;
import com.driveeasy.crfms.vehicle.VehicleDtos.CategoryView;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Requirement 2: the admin manages vehicle categories and rental rates. */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {
    private final VehicleCategoryRepository categories;
    private final VehicleRepository vehicles;

    public CategoryController(VehicleCategoryRepository categories, VehicleRepository vehicles) {
        this.categories = categories;
        this.vehicles = vehicles;
    }

    @GetMapping
    public List<CategoryView> list() {
        return categories.findAllByOrderByNameAsc().stream().map(CategoryView::of).toList();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryView create(@Valid @RequestBody CategoryRequest r) {
        categories.findByNameIgnoreCase(r.name().trim()).ifPresent(c -> { throw ApiException.conflict("Category name already exists"); });
        VehicleCategory c = new VehicleCategory();
        apply(c, r);
        return CategoryView.of(categories.save(c));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CategoryView update(@PathVariable Long id, @Valid @RequestBody CategoryRequest r) {
        VehicleCategory c = categories.findById(id).orElseThrow(() -> ApiException.notFound("Category not found"));
        apply(c, r);
        return CategoryView.of(categories.save(c));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        if (vehicles.countByCategoryId(id) > 0) throw ApiException.conflict("Vehicles still use this category");
        categories.deleteById(id);
    }

    private void apply(VehicleCategory c, CategoryRequest r) {
        c.setName(r.name().trim());
        c.setDescription(r.description());
        c.setDailyRate(r.dailyRate());
        c.setDriverDailyRate(r.driverDailyRate());
        c.setLateFeePerHour(r.lateFeePerHour());
        c.setFreeKmPerDay(r.freeKmPerDay());
        c.setExtraKmRate(r.extraKmRate());
        c.setDepositAmount(r.depositAmount());
        c.setDifferentBranchFee(r.differentBranchFee());
        c.setFuelPricePerLitre(r.fuelPricePerLitre());
        c.setDriverOnly(r.driverOnly());
    }
}

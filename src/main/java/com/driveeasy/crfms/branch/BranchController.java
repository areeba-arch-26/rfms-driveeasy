package com.driveeasy.crfms.branch;

import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.vehicle.VehicleRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Requirement 2: the admin manages branches. Everyone logged in may read them (search filters). */
@RestController
@RequestMapping("/api/branches")
public class BranchController {
    public record BranchRequest(@NotBlank String name, @NotBlank String city, String address, String phone) {}
    public record BranchView(Long id, String name, String city, String address, String phone) {
        static BranchView of(Branch b) { return new BranchView(b.getId(), b.getName(), b.getCity(), b.getAddress(), b.getPhone()); }
    }

    private final BranchRepository branches;
    private final VehicleRepository vehicles;

    public BranchController(BranchRepository branches, VehicleRepository vehicles) {
        this.branches = branches;
        this.vehicles = vehicles;
    }

    @GetMapping
    public List<BranchView> list() {
        return branches.findAllByOrderByCityAscNameAsc().stream().map(BranchView::of).toList();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public BranchView create(@Valid @RequestBody BranchRequest r) {
        Branch b = new Branch();
        apply(b, r);
        return BranchView.of(branches.save(b));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public BranchView update(@PathVariable Long id, @Valid @RequestBody BranchRequest r) {
        Branch b = branches.findById(id).orElseThrow(() -> ApiException.notFound("Branch not found"));
        apply(b, r);
        return BranchView.of(branches.save(b));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        if (vehicles.countByBranchIdAndActiveTrue(id) > 0) {
            throw ApiException.conflict("Move or remove the vehicles of this branch first");
        }
        branches.deleteById(id);
    }

    private void apply(Branch b, BranchRequest r) {
        b.setName(r.name());
        b.setCity(r.city());
        b.setAddress(r.address());
        b.setPhone(r.phone());
    }
}

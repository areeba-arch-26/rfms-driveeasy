package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.storage.FileStorageService;
import com.driveeasy.crfms.vehicle.VehicleDtos.VehicleRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

/** Requirement 4: add, edit, remove vehicles and attach photos. */
@Service
public class VehicleService {
    private final VehicleRepository vehicles;
    private final VehicleCategoryRepository categories;
    private final BranchRepository branches;
    private final FileStorageService storage;

    public VehicleService(VehicleRepository vehicles, VehicleCategoryRepository categories, BranchRepository branches,
                          FileStorageService storage) {
        this.vehicles = vehicles;
        this.categories = categories;
        this.branches = branches;
        this.storage = storage;
    }

    @Transactional
    public Vehicle create(VehicleRequest r) {
        if (vehicles.existsByRegistrationNoIgnoreCase(r.registrationNo().trim())) {
            throw ApiException.conflict("A vehicle with this registration number already exists");
        }
        Vehicle v = new Vehicle();
        apply(v, r);
        v.resetServicePlan(LocalDate.now());
        return vehicles.save(v);
    }

    @Transactional
    public Vehicle update(Long id, VehicleRequest r) {
        Vehicle v = get(id);
        if (!v.getRegistrationNo().equalsIgnoreCase(r.registrationNo().trim())
                && vehicles.existsByRegistrationNoIgnoreCase(r.registrationNo().trim())) {
            throw ApiException.conflict("A vehicle with this registration number already exists");
        }
        boolean planChanged = r.serviceIntervalKm() != null && !r.serviceIntervalKm().equals(v.getServiceIntervalKm())
                || r.serviceIntervalDays() != null && !r.serviceIntervalDays().equals(v.getServiceIntervalDays());
        apply(v, r);
        if (planChanged) v.resetServicePlan(LocalDate.now());
        return vehicles.save(v);
    }

    /** "Remove" keeps old bookings and invoices intact, so the vehicle is only deactivated. */
    @Transactional
    public void remove(Long id) {
        Vehicle v = get(id);
        if (v.getStatus() == VehicleStatus.RENTED || v.getStatus() == VehicleStatus.BOOKED) {
            throw ApiException.conflict("This vehicle has active bookings and cannot be removed");
        }
        v.setActive(false);
        vehicles.save(v);
    }

    @Transactional
    public Vehicle addPhotos(Long id, List<MultipartFile> files) {
        Vehicle v = get(id);
        v.getPhotos().addAll(storage.storeAll(files, "vehicles"));
        return vehicles.save(v);
    }

    @Transactional
    public Vehicle removePhoto(Long id, String path) {
        Vehicle v = get(id);
        v.getPhotos().remove(path);
        return vehicles.save(v);
    }

    public Vehicle get(Long id) {
        return vehicles.findById(id).filter(Vehicle::isActive).orElseThrow(() -> ApiException.notFound("Vehicle not found"));
    }

    private void apply(Vehicle v, VehicleRequest r) {
        VehicleCategory c = categories.findById(r.categoryId()).orElseThrow(() -> ApiException.badRequest("Category not found"));
        Branch b = branches.findById(r.branchId()).orElseThrow(() -> ApiException.badRequest("Branch not found"));
        v.setRegistrationNo(r.registrationNo().trim().toUpperCase());
        v.setMake(r.make().trim());
        v.setModel(r.model().trim());
        v.setModelYear(r.modelYear());
        v.setCategory(c);
        v.setBranch(b);
        v.setTransmission(r.transmission());
        if (r.fuelType() != null) v.setFuelType(r.fuelType());
        if (r.odometer() != null) v.setOdometer(Math.max(0, r.odometer()));
        if (r.fuelLevelPercent() != null) v.setFuelLevelPercent(Math.min(100, Math.max(0, r.fuelLevelPercent())));
        if (r.tankCapacityLitres() != null && r.tankCapacityLitres() > 0) v.setTankCapacityLitres(r.tankCapacityLitres());
        if (r.serviceIntervalKm() != null) v.setServiceIntervalKm(r.serviceIntervalKm());
        if (r.serviceIntervalDays() != null) v.setServiceIntervalDays(r.serviceIntervalDays());
    }
}

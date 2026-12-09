package com.driveeasy.crfms.vehicle;

import com.driveeasy.crfms.vehicle.VehicleDtos.AvailableVehicleView;
import com.driveeasy.crfms.vehicle.VehicleDtos.SearchCriteria;
import com.driveeasy.crfms.vehicle.VehicleDtos.VehicleRequest;
import com.driveeasy.crfms.vehicle.VehicleDtos.VehicleView;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Requirements 4 and 5: fleet management and customer search. */
@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {
    private final VehicleService service;
    private final VehicleRepository vehicles;
    private final VehicleSearchService searchService;

    public VehicleController(VehicleService service, VehicleRepository vehicles, VehicleSearchService searchService) {
        this.service = service;
        this.vehicles = vehicles;
        this.searchService = searchService;
    }

    @GetMapping("/search")
    public List<AvailableVehicleView> search(@RequestParam(required = false) String city,
                                             @RequestParam(required = false) Long branchId,
                                             @RequestParam(required = false) Long categoryId,
                                             @RequestParam(required = false) Transmission transmission,
                                             @RequestParam(required = false) BigDecimal maxPrice,
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
                                             @RequestParam(defaultValue = "false") boolean withDriver) {
        return searchService.search(new SearchCriteria(city, branchId, categoryId, transmission, maxPrice, from, to, withDriver));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('BRANCH_STAFF','FLEET_MANAGER','ADMIN')")
    public List<VehicleView> list(@RequestParam(required = false) Long branchId) {
        List<Vehicle> list = branchId == null ? vehicles.findByActiveTrueOrderByRegistrationNoAsc()
                : vehicles.findByActiveTrueAndBranchIdOrderByRegistrationNoAsc(branchId);
        return list.stream().map(VehicleView::of).toList();
    }

    @GetMapping("/{id}")
    public VehicleView get(@PathVariable Long id) {
        return VehicleView.of(service.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('FLEET_MANAGER','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleView create(@Valid @RequestBody VehicleRequest r) {
        return VehicleView.of(service.create(r));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('FLEET_MANAGER','ADMIN')")
    public VehicleView update(@PathVariable Long id, @Valid @RequestBody VehicleRequest r) {
        return VehicleView.of(service.update(id, r));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('FLEET_MANAGER','ADMIN')")
    public void remove(@PathVariable Long id) {
        service.remove(id);
    }

    @PostMapping(path = "/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('FLEET_MANAGER','ADMIN')")
    public VehicleView addPhotos(@PathVariable Long id, @RequestParam("files") List<MultipartFile> files) {
        return VehicleView.of(service.addPhotos(id, files));
    }

    @DeleteMapping("/{id}/photos")
    @PreAuthorize("hasAnyRole('FLEET_MANAGER','ADMIN')")
    public VehicleView removePhoto(@PathVariable Long id, @RequestParam("path") String path) {
        return VehicleView.of(service.removePhoto(id, path));
    }
}

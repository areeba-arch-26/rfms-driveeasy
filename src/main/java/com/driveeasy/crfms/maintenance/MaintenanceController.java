package com.driveeasy.crfms.maintenance;

import com.driveeasy.crfms.maintenance.MaintenanceService.DueAlert;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/maintenance")
@PreAuthorize("hasAnyRole('FLEET_MANAGER','ADMIN','BRANCH_STAFF')")
public class MaintenanceController {
    public record ScheduleRequest(@NotNull Long vehicleId, @NotNull MaintenanceType type, @NotNull LocalDate scheduledDate, String notes) {}
    public record CompleteRequest(BigDecimal cost, Integer odometer, String notes) {}
    public record MaintenanceView(Long id, Long vehicleId, String vehicle, String type, String status, LocalDate scheduledDate,
                                  LocalDate completedDate, Integer odometerAtService, BigDecimal cost, String notes) {
        static MaintenanceView of(MaintenanceRecord m) {
            return new MaintenanceView(m.getId(), m.getVehicle().getId(), m.getVehicle().displayName(), m.getType().name(),
                    m.getStatus().name(), m.getScheduledDate(), m.getCompletedDate(), m.getOdometerAtService(), m.getCost(), m.getNotes());
        }
    }

    private final MaintenanceService service;

    public MaintenanceController(MaintenanceService service) { this.service = service; }

    @GetMapping
    public List<MaintenanceView> history(@RequestParam(required = false) Long vehicleId) {
        return service.history(vehicleId).stream().map(MaintenanceView::of).toList();
    }

    @GetMapping("/due")
    public List<DueAlert> due() {
        return service.dueAlerts();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('FLEET_MANAGER','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public MaintenanceView schedule(@Valid @RequestBody ScheduleRequest r) {
        return MaintenanceView.of(service.schedule(r.vehicleId(), r.type(), r.scheduledDate(), r.notes()));
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasAnyRole('FLEET_MANAGER','ADMIN')")
    public MaintenanceView start(@PathVariable Long id) {
        return MaintenanceView.of(service.start(id));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAnyRole('FLEET_MANAGER','ADMIN')")
    public MaintenanceView complete(@PathVariable Long id, @RequestBody CompleteRequest r) {
        return MaintenanceView.of(service.complete(id, r.cost(), r.odometer(), r.notes()));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('FLEET_MANAGER','ADMIN')")
    public MaintenanceView cancel(@PathVariable Long id) {
        return MaintenanceView.of(service.cancel(id));
    }
}

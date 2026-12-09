package com.driveeasy.crfms.vehicle;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class VehicleDtos {
    private VehicleDtos() {}

    public record CategoryRequest(@NotBlank String name, String description,
                                  @NotNull @DecimalMin("0.0") BigDecimal dailyRate,
                                  @NotNull @DecimalMin("0.0") BigDecimal driverDailyRate,
                                  @NotNull @DecimalMin("0.0") BigDecimal lateFeePerHour,
                                  @NotNull Integer freeKmPerDay,
                                  @NotNull @DecimalMin("0.0") BigDecimal extraKmRate,
                                  @NotNull @DecimalMin("0.0") BigDecimal depositAmount,
                                  @NotNull @DecimalMin("0.0") BigDecimal differentBranchFee,
                                  @NotNull @DecimalMin("0.0") BigDecimal fuelPricePerLitre,
                                  boolean driverOnly) {}

    public record CategoryView(Long id, String name, String description, BigDecimal dailyRate, BigDecimal driverDailyRate,
                               BigDecimal lateFeePerHour, Integer freeKmPerDay, BigDecimal extraKmRate,
                               BigDecimal depositAmount, BigDecimal differentBranchFee, BigDecimal fuelPricePerLitre,
                               boolean driverOnly) {
        public static CategoryView of(VehicleCategory c) {
            return new CategoryView(c.getId(), c.getName(), c.getDescription(), c.getDailyRate(), c.getDriverDailyRate(),
                    c.getLateFeePerHour(), c.getFreeKmPerDay(), c.getExtraKmRate(), c.getDepositAmount(),
                    c.getDifferentBranchFee(), c.getFuelPricePerLitre(), c.isDriverOnly());
        }
    }

    public record VehicleRequest(@NotBlank String registrationNo, @NotBlank String make, @NotBlank String model,
                                 Integer modelYear, @NotNull Long categoryId, @NotNull Long branchId,
                                 @NotNull Transmission transmission, String fuelType, Integer odometer,
                                 Integer fuelLevelPercent, Integer tankCapacityLitres,
                                 Integer serviceIntervalKm, Integer serviceIntervalDays) {}

    public record VehicleView(Long id, String registrationNo, String make, String model, Integer modelYear,
                              Long categoryId, String categoryName, Long branchId, String branchName, String city,
                              String transmission, String fuelType, String status, int odometer, int fuelLevelPercent,
                              int tankCapacityLitres, BigDecimal dailyRate, boolean driverOnly, List<String> photos,
                              Integer serviceIntervalKm, Integer serviceIntervalDays, Integer nextServiceKm,
                              LocalDate nextServiceDate, boolean serviceDue) {
        public static VehicleView of(Vehicle v) {
            VehicleCategory c = v.getCategory();
            return new VehicleView(v.getId(), v.getRegistrationNo(), v.getMake(), v.getModel(), v.getModelYear(),
                    c.getId(), c.getName(), v.getBranch().getId(), v.getBranch().getName(), v.getBranch().getCity(),
                    v.getTransmission().name(), v.getFuelType(), v.getStatus().name(), v.getOdometer(),
                    v.getFuelLevelPercent(), v.getTankCapacityLitres(), c.getDailyRate(), c.isDriverOnly(),
                    List.copyOf(v.getPhotos()), v.getServiceIntervalKm(), v.getServiceIntervalDays(),
                    v.getNextServiceKm(), v.getNextServiceDate(), v.isServiceDue(LocalDate.now()));
        }
    }

    /** A search hit: the vehicle plus the price estimate for the searched dates. */
    public record AvailableVehicleView(VehicleView vehicle, long days, BigDecimal estimatedRent, BigDecimal depositAmount) {}

    public record SearchCriteria(String city, Long branchId, Long categoryId, Transmission transmission,
                                 BigDecimal maxPrice, LocalDateTime from, LocalDateTime to, boolean withDriver) {}
}

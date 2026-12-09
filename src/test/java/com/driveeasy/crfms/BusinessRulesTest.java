package com.driveeasy.crfms;

import com.driveeasy.crfms.billing.BillingService;
import com.driveeasy.crfms.billing.ChargeContext;
import com.driveeasy.crfms.billing.ChargeLine;
import com.driveeasy.crfms.billing.calculators.ExtraMileageCalculator;
import com.driveeasy.crfms.billing.calculators.FuelShortfallCalculator;
import com.driveeasy.crfms.billing.calculators.LateFineCalculator;
import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.booking.rules.BookingContext;
import com.driveeasy.crfms.booking.rules.SelfDriveEligibilityRule;
import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.inspection.Inspection;
import com.driveeasy.crfms.user.Customer;
import com.driveeasy.crfms.user.DocumentVerifier;
import com.driveeasy.crfms.vehicle.Vehicle;
import com.driveeasy.crfms.vehicle.VehicleCategory;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plain unit tests: they show that each pricing rule and booking rule can be tested alone (high cohesion, low coupling). */
class BusinessRulesTest {

    private ChargeContext context(LocalDateTime returnedAt, int pickupFuel, int returnFuel, int pickupKm, int returnKm) {
        VehicleCategory cat = new VehicleCategory();
        cat.setDailyRate(new BigDecimal("8000"));
        cat.setLateFeePerHour(new BigDecimal("700"));
        cat.setFreeKmPerDay(200);
        cat.setExtraKmRate(new BigDecimal("30"));
        cat.setFuelPricePerLitre(new BigDecimal("300"));
        Vehicle v = new Vehicle();
        v.setTankCapacityLitres(50);
        v.setCategory(cat);
        Branch branch = new Branch();
        branch.setId(1L);
        Booking b = new Booking();
        b.setVehicle(v);
        b.setPickupBranch(branch);
        b.setStartAt(LocalDateTime.of(2026, 12, 1, 10, 0));
        b.setEndAt(LocalDateTime.of(2026, 12, 4, 10, 0));
        Inspection pickup = new Inspection();
        pickup.setFuelLevelPercent(pickupFuel);
        pickup.setOdometer(pickupKm);
        Inspection ret = new Inspection();
        ret.setFuelLevelPercent(returnFuel);
        ret.setOdometer(returnKm);
        return new ChargeContext(b, cat, pickup, ret, returnedAt, branch, 3);
    }

    @Test
    void lateFineIsChargedPerStartedHour() {
        // due 4 Dec 10:00, returned 4 Dec 14:30 -> 5 started hours x 700 = 3500
        List<ChargeLine> lines = new LateFineCalculator().calculate(context(LocalDateTime.of(2026, 12, 4, 14, 30), 80, 80, 1000, 1100));
        assertEquals(1, lines.size());
        assertEquals(0, new BigDecimal("3500").compareTo(lines.get(0).amount()));
    }

    @Test
    void noLateFineWhenReturnedOnTime() {
        assertTrue(new LateFineCalculator().calculate(context(LocalDateTime.of(2026, 12, 4, 9, 0), 80, 80, 1000, 1100)).isEmpty());
    }

    @Test
    void fuelShortfallIsPaidInLitres() {
        // 80% -> 60% of a 50 L tank = 10 L x 300 = 3000
        List<ChargeLine> lines = new FuelShortfallCalculator().calculate(context(LocalDateTime.of(2026, 12, 4, 9, 0), 80, 60, 1000, 1100));
        assertEquals(0, new BigDecimal("3000").compareTo(lines.get(0).amount()));
    }

    @Test
    void extraMileageOnlyAboveFreeKm() {
        // 3 days x 200 free km = 600. Driven 700 -> 100 extra x 30 = 3000
        List<ChargeLine> lines = new ExtraMileageCalculator().calculate(context(LocalDateTime.of(2026, 12, 4, 9, 0), 80, 80, 1000, 1700));
        assertEquals(0, new BigDecimal("3000").compareTo(lines.get(0).amount()));
    }

    @Test
    void billableDaysAreStartedBlocksOf24Hours() {
        BillingService billing = new BillingService(List.of(), null);
        assertEquals(1, billing.billableDays(LocalDateTime.of(2026, 12, 1, 10, 0), LocalDateTime.of(2026, 12, 1, 15, 0)));
        assertEquals(3, billing.billableDays(LocalDateTime.of(2026, 12, 1, 10, 0), LocalDateTime.of(2026, 12, 4, 10, 0)));
        assertEquals(4, billing.billableDays(LocalDateTime.of(2026, 12, 1, 10, 0), LocalDateTime.of(2026, 12, 4, 10, 1)));
    }

    @Test
    void customerUnder21CannotRentSelfDrive() {
        SelfDriveEligibilityRule rule = new SelfDriveEligibilityRule(new DocumentVerifier());
        Customer c = new Customer();
        c.setDateOfBirth(LocalDate.now().minusYears(19));
        c.setLicenseExpiry(LocalDate.now().plusYears(2));
        BookingContext ctx = new BookingContext(c, new Vehicle(), LocalDateTime.now().plusDays(1), LocalDateTime.now().plusDays(2), false);
        assertThrows(ApiException.class, () -> rule.check(ctx));
    }

    @Test
    void customerWithExpiredLicenceCannotRentSelfDriveButCanWithDriver() {
        SelfDriveEligibilityRule rule = new SelfDriveEligibilityRule(new DocumentVerifier());
        Customer c = new Customer();
        c.setDateOfBirth(LocalDate.now().minusYears(30));
        c.setLicenseExpiry(LocalDate.now().minusDays(1));
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        assertThrows(ApiException.class, () -> rule.check(new BookingContext(c, new Vehicle(), start, start.plusDays(1), false)));
        rule.check(new BookingContext(c, new Vehicle(), start, start.plusDays(1), true)); // with a driver: allowed
    }
}

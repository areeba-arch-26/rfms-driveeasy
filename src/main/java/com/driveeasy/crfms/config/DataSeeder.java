package com.driveeasy.crfms.config;

import com.driveeasy.crfms.billing.BillingService;
import com.driveeasy.crfms.billing.ChargeContext;
import com.driveeasy.crfms.billing.Invoice;
import com.driveeasy.crfms.booking.*;
import com.driveeasy.crfms.branch.Branch;
import com.driveeasy.crfms.branch.BranchRepository;
import com.driveeasy.crfms.feedback.*;
import com.driveeasy.crfms.inspection.DamageItem;
import com.driveeasy.crfms.inspection.Inspection;
import com.driveeasy.crfms.inspection.InspectionRepository;
import com.driveeasy.crfms.inspection.InspectionType;
import com.driveeasy.crfms.maintenance.*;
import com.driveeasy.crfms.notification.NotificationService;
import com.driveeasy.crfms.payment.PaymentService;
import com.driveeasy.crfms.user.*;
import com.driveeasy.crfms.vehicle.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Sample data for the demo. It runs once, only when the database has no users yet. */
@Component
public class DataSeeder implements CommandLineRunner {
    private static final String PASSWORD = "Pass@123";

    private final UserRepository users;
    private final BranchRepository branches;
    private final VehicleCategoryRepository categories;
    private final VehicleRepository vehicles;
    private final BookingRepository bookings;
    private final InspectionRepository inspections;
    private final RentalAgreementRepository agreements;
    private final DriverAssignmentRepository assignments;
    private final MaintenanceRepository maintenance;
    private final FeedbackRepository feedbacks;
    private final ComplaintRepository complaints;
    private final BillingService billing;
    private final PaymentService payments;
    private final VehicleStatusService vehicleStatus;
    private final NotificationService notifications;
    private final PasswordEncoder encoder;

    public DataSeeder(UserRepository users, BranchRepository branches, VehicleCategoryRepository categories, VehicleRepository vehicles,
                      BookingRepository bookings, InspectionRepository inspections, RentalAgreementRepository agreements,
                      DriverAssignmentRepository assignments, MaintenanceRepository maintenance, FeedbackRepository feedbacks,
                      ComplaintRepository complaints, BillingService billing, PaymentService payments,
                      VehicleStatusService vehicleStatus, NotificationService notifications, PasswordEncoder encoder) {
        this.users = users;
        this.branches = branches;
        this.categories = categories;
        this.vehicles = vehicles;
        this.bookings = bookings;
        this.inspections = inspections;
        this.agreements = agreements;
        this.assignments = assignments;
        this.maintenance = maintenance;
        this.feedbacks = feedbacks;
        this.complaints = complaints;
        this.billing = billing;
        this.payments = payments;
        this.vehicleStatus = vehicleStatus;
        this.notifications = notifications;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.count() > 0) return;

        // ---- branches (3 cities) ----
        List<Branch> br = new ArrayList<>();
        br.add(branch("Peshawar Saddar", "Peshawar", "Saddar Road", "091-5271001"));
        br.add(branch("Peshawar University Town", "Peshawar", "University Town", "091-5841002"));
        br.add(branch("Islamabad F-10", "Islamabad", "F-10 Markaz", "051-2210003"));
        br.add(branch("Islamabad Blue Area", "Islamabad", "Jinnah Avenue", "051-2270004"));
        br.add(branch("Lahore Gulberg", "Lahore", "Main Boulevard Gulberg", "042-3587005"));
        br.add(branch("Lahore DHA", "Lahore", "Phase 5 DHA", "042-3573006"));

        // ---- categories and rates ----
        VehicleCategory economy = category("Economy", "Small and fuel efficient", "6000", "2000", "500", 200, "25", "20000", "3000", false);
        VehicleCategory sedan = category("Sedan", "Comfortable family car", "8000", "2500", "700", 200, "30", "30000", "3500", false);
        VehicleCategory suv = category("SUV", "Spacious, good for long trips", "12000", "3000", "1000", 250, "40", "50000", "4000", false);
        VehicleCategory luxury = category("Luxury", "Premium cars, chauffeur driven only", "25000", "4000", "2500", 250, "80", "100000", "6000", true);
        VehicleCategory van = category("Van", "12 seat vans for groups", "15000", "3000", "1200", 300, "45", "60000", "5000", false);

        // ---- vehicles ----
        List<Vehicle> v = new ArrayList<>();
        v.add(vehicle("PBA-101", "Suzuki", "Alto", 2022, economy, br.get(0), Transmission.MANUAL, 21000, 80, 27));
        v.add(vehicle("PBA-102", "Suzuki", "Cultus", 2021, economy, br.get(1), Transmission.MANUAL, 34000, 70, 35));
        v.add(vehicle("ICT-103", "Toyota", "Vitz", 2020, economy, br.get(2), Transmission.AUTOMATIC, 41000, 90, 36));
        v.add(vehicle("LEA-104", "Suzuki", "Wagon R", 2023, economy, br.get(4), Transmission.AUTOMATIC, 9000, 100, 32));
        v.add(vehicle("PBA-201", "Toyota", "Corolla", 2022, sedan, br.get(0), Transmission.AUTOMATIC, 28000, 85, 50));
        v.add(vehicle("ICT-202", "Honda", "City", 2021, sedan, br.get(3), Transmission.MANUAL, 39000, 75, 40));
        v.add(vehicle("LEA-203", "Honda", "Civic", 2023, sedan, br.get(5), Transmission.AUTOMATIC, 12000, 95, 47));
        v.add(vehicle("PBA-204", "Toyota", "Yaris", 2022, sedan, br.get(1), Transmission.AUTOMATIC, 26000, 60, 42));
        v.add(vehicle("PBA-301", "Toyota", "Fortuner", 2022, suv, br.get(1), Transmission.AUTOMATIC, 33000, 80, 80));
        v.add(vehicle("ICT-302", "Kia", "Sportage", 2023, suv, br.get(2), Transmission.AUTOMATIC, 15000, 90, 54));
        v.add(vehicle("LEA-303", "Hyundai", "Tucson", 2021, suv, br.get(4), Transmission.AUTOMATIC, 47000, 70, 62));
        v.add(vehicle("ICT-401", "Mercedes", "E-Class", 2022, luxury, br.get(3), Transmission.AUTOMATIC, 18000, 90, 66));
        v.add(vehicle("LEA-402", "BMW", "5 Series", 2021, luxury, br.get(5), Transmission.AUTOMATIC, 25000, 80, 68));
        v.add(vehicle("PBA-403", "Audi", "A6", 2022, luxury, br.get(0), Transmission.AUTOMATIC, 22000, 85, 73));
        v.add(vehicle("PBA-501", "Toyota", "Hiace", 2020, van, br.get(0), Transmission.MANUAL, 62000, 70, 70));
        v.add(vehicle("LEA-502", "Toyota", "Hiace", 2021, van, br.get(4), Transmission.MANUAL, 51000, 65, 70));

        // ---- people (every demo account uses the password Pass@123) ----
        Admin admin = new Admin();
        fill(admin, "Admin User", "admin@driveeasy.com", "0300-1000001");
        users.save(admin);
        FleetManager manager = new FleetManager();
        fill(manager, "Farhan Manager", "manager@driveeasy.com", "0300-1000002");
        users.save(manager);
        for (int i = 0; i < 3; i++) {
            BranchStaff s = new BranchStaff();
            String[] names = {"Peshawar", "Islamabad", "Lahore"};
            fill(s, "Staff " + names[i], "staff." + names[i].toLowerCase() + "@driveeasy.com", "0300-200000" + i);
            s.setBranch(br.get(i * 2));
            users.save(s);
        }
        List<Driver> drivers = new ArrayList<>();
        String[] driverNames = {"Imran Khan", "Bilal Ahmed", "Zahid Shah"};
        for (int i = 0; i < 3; i++) {
            Driver d = new Driver();
            fill(d, driverNames[i], "driver" + (i + 1) + "@driveeasy.com", "0300-300000" + i);
            d.setDrivingLicenseNo("DL-77" + i + "21");
            d.setExperienceYears(5 + i * 3);
            drivers.add((Driver) users.save(d));
        }
        Customer ali = customer("Ali Raza", "ali@example.com", "0311-4000001", LocalDate.of(1996, 5, 14), "3520112345671", "LHR-2290-11", LocalDate.now().plusYears(3), VerificationStatus.APPROVED);
        Customer sara = customer("Sara Khan", "sara@example.com", "0311-4000002", LocalDate.now().minusYears(19), "3520198765432", "PSH-1180-02", LocalDate.now().plusYears(2), VerificationStatus.APPROVED);
        Customer omar = customer("Omar Farooq", "omar@example.com", "0311-4000003", LocalDate.of(1990, 9, 2), "3520155512345", "ISB-5521-90", LocalDate.now().plusYears(1), VerificationStatus.PENDING);
        Customer hina = customer("Hina Malik", "hina@example.com", "0311-4000004", LocalDate.of(1988, 1, 20), "3520144411122", "LHR-0011-88", LocalDate.now().minusMonths(2), VerificationStatus.APPROVED);

        // ---- finished rentals with real invoices (so the dashboards have data) ----
        Booking c1 = completed(ali, v.get(4), br.get(0), br.get(0), 40, 3, false, 0, 520, 20, null);
        Booking c2 = completed(ali, v.get(8), br.get(1), br.get(1), 30, 4, true, 6, 1200, 40, "Scratch on rear bumper|8000");
        Booking c3 = completed(ali, v.get(9), br.get(2), br.get(3), 22, 2, false, 0, 380, 0, null);
        Booking c4 = completed(sara, v.get(3), br.get(4), br.get(4), 15, 2, true, 3, 300, 0, null);
        Booking c5 = completed(ali, v.get(11), br.get(3), br.get(3), 9, 1, true, 0, 150, 0, null);
        feedback(c1, ali, 5, "Smooth pickup and a clean car.");
        feedback(c2, ali, 4, "Good SUV, the late fine was fair.");
        feedback(c5, ali, 5, "Driver was very professional.");
        Complaint complaint = new Complaint();
        complaint.setCustomer(ali);
        complaint.setBooking(c3);
        complaint.setSubject("Return branch fee");
        complaint.setDescription("I was not told about the different branch fee at the counter.");
        complaints.save(complaint);

        // ---- a late rental (picked up 3 days ago, was due 5 hours ago) ----
        LocalDateTime now = LocalDateTime.now();
        Booking late = new Booking();
        fillBooking(late, sara, v.get(7), br.get(1), br.get(1), now.minusDays(3), now.minusHours(5), true);
        late.setStatus(BookingStatus.PICKED_UP);
        late.setPickedUpAt(now.minusDays(3));
        bookings.save(late);
        payments.collectDeposit(late, late.getDepositAmount(), "CARD");
        pickupInspection(late, v.get(7));
        RentalAgreement ag = new RentalAgreement();
        ag.setBooking(late);
        ag.setTerms("Seeded agreement (accepted)");
        ag.setAccepted(true);
        ag.setAcceptedAt(now.minusDays(3));
        agreements.save(ag);
        DriverAssignment lateTrip = new DriverAssignment();
        lateTrip.setBooking(late);
        lateTrip.setDriver(drivers.get(0));
        lateTrip.setTripStatus(TripStatus.ON_TRIP);
        assignments.save(lateTrip);
        vehicleStatus.refresh(v.get(7));

        // ---- an upcoming booking that needs a driver (for the fleet manager demo) ----
        Booking upcoming = new Booking();
        fillBooking(upcoming, ali, v.get(13), br.get(0), br.get(0), now.plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0),
                now.plusDays(3).withHour(10).withMinute(0).withSecond(0).withNano(0), true);
        bookings.save(upcoming);
        payments.collectDeposit(upcoming, upcoming.getDepositAmount(), "EASYPAISA");
        vehicleStatus.refresh(v.get(13));

        // ---- maintenance: one vehicle due, one scheduled, one in the workshop ----
        Vehicle due = v.get(14);
        due.setNextServiceKm(due.getOdometer() + 300);
        vehicles.save(due);
        MaintenanceRecord planned = new MaintenanceRecord();
        planned.setVehicle(v.get(12));
        planned.setType(MaintenanceType.SERVICE);
        planned.setScheduledDate(LocalDate.now().plusDays(6));
        planned.setNotes("Oil change and brake check");
        maintenance.save(planned);
        MaintenanceRecord inShop = new MaintenanceRecord();
        inShop.setVehicle(v.get(15));
        inShop.setType(MaintenanceType.REPAIR);
        inShop.setStatus(MaintenanceStatus.IN_PROGRESS);
        inShop.setScheduledDate(LocalDate.now());
        inShop.setNotes("AC compressor repair");
        maintenance.save(inShop);
        vehicleStatus.refresh(v.get(15));
        MaintenanceRecord history = new MaintenanceRecord();
        history.setVehicle(v.get(4));
        history.setType(MaintenanceType.SERVICE);
        history.setStatus(MaintenanceStatus.COMPLETED);
        history.setScheduledDate(LocalDate.now().minusDays(60));
        history.setCompletedDate(LocalDate.now().minusDays(59));
        history.setOdometerAtService(26000);
        history.setCost(new BigDecimal("14500"));
        history.setNotes("10,000 km service");
        maintenance.save(history);

        notifications.notifyUser(ali, "WELCOME", "Welcome to DriveEasy Rentals. Your documents are approved, so you can book any vehicle.");
        notifications.notifyUser(sara, "LATE_RETURN", "Your rental #" + late.getId() + " is overdue. Late fines apply per hour until the vehicle is returned.");
        notifications.notifyManagers("LATE_RETURN", "Rental #" + late.getId() + " (" + v.get(7).displayName() + ") is late.", "LATE-" + late.getId());
    }

    // ------------------------------------------------------------------ helpers
    private Branch branch(String name, String city, String address, String phone) {
        Branch b = new Branch();
        b.setName(name);
        b.setCity(city);
        b.setAddress(address);
        b.setPhone(phone);
        return branches.save(b);
    }

    private VehicleCategory category(String name, String desc, String daily, String driver, String late, int freeKm, String extraKm,
                                     String deposit, String branchFee, boolean driverOnly) {
        VehicleCategory c = new VehicleCategory();
        c.setName(name);
        c.setDescription(desc);
        c.setDailyRate(new BigDecimal(daily));
        c.setDriverDailyRate(new BigDecimal(driver));
        c.setLateFeePerHour(new BigDecimal(late));
        c.setFreeKmPerDay(freeKm);
        c.setExtraKmRate(new BigDecimal(extraKm));
        c.setDepositAmount(new BigDecimal(deposit));
        c.setDifferentBranchFee(new BigDecimal(branchFee));
        c.setFuelPricePerLitre(new BigDecimal("300"));
        c.setDriverOnly(driverOnly);
        return categories.save(c);
    }

    private Vehicle vehicle(String reg, String make, String model, int year, VehicleCategory cat, Branch branch,
                            Transmission t, int odo, int fuel, int tank) {
        Vehicle v = new Vehicle();
        v.setRegistrationNo(reg);
        v.setMake(make);
        v.setModel(model);
        v.setModelYear(year);
        v.setCategory(cat);
        v.setBranch(branch);
        v.setTransmission(t);
        v.setOdometer(odo);
        v.setFuelLevelPercent(fuel);
        v.setTankCapacityLitres(tank);
        v.resetServicePlan(LocalDate.now());
        return vehicles.save(v);
    }

    private void fill(User u, String name, String email, String phone) {
        u.setName(name);
        u.setEmail(email);
        u.setPhone(phone);
        u.setPasswordHash(encoder.encode(u.getRole() == Role.ADMIN ? "Admin@123" : PASSWORD));
    }

    private Customer customer(String name, String email, String phone, LocalDate dob, String cnic, String licence,
                              LocalDate expiry, VerificationStatus status) {
        Customer c = new Customer();
        fill(c, name, email, phone);
        c.setDateOfBirth(dob);
        c.setCnicNumber(cnic);
        c.setLicenseNumber(licence);
        c.setLicenseExpiry(expiry);
        c.setVerificationStatus(status);
        return users.save(c);
    }

    private void fillBooking(Booking b, Customer c, Vehicle v, Branch pickup, Branch ret, LocalDateTime start, LocalDateTime end, boolean withDriver) {
        VehicleCategory cat = v.getCategory();
        boolean different = !pickup.getId().equals(ret.getId());
        b.setCustomer(c);
        b.setVehicle(v);
        b.setPickupBranch(pickup);
        b.setReturnBranch(ret);
        b.setStartAt(start);
        b.setEndAt(end);
        b.setWithDriver(withDriver);
        b.setEstimatedRent(billing.estimateRent(cat, start, end, withDriver, different));
        b.setDifferentBranchFee(different ? cat.getDifferentBranchFee() : BigDecimal.ZERO);
        b.setDepositAmount(cat.getDepositAmount());
    }

    private Inspection pickupInspection(Booking b, Vehicle v) {
        Inspection i = new Inspection();
        i.setBooking(b);
        i.setType(InspectionType.PICKUP);
        i.setFuelLevelPercent(v.getFuelLevelPercent());
        i.setOdometer(v.getOdometer());
        i.setNotes("Seeded pickup inspection");
        return inspections.save(i);
    }

    /** Creates a finished rental and runs it through the real BillingService, so the invoice is genuine. */
    private Booking completed(Customer c, Vehicle v, Branch pickup, Branch ret, int daysAgo, int days, boolean withDriver,
                              int lateHours, int km, int fuelDropPercent, String damage) {
        LocalDateTime start = LocalDateTime.now().minusDays(daysAgo).withHour(10).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end = start.plusDays(days);
        Booking b = new Booking();
        fillBooking(b, c, v, pickup, ret, start, end, withDriver);
        b.setStatus(BookingStatus.COMPLETED);
        b.setPickedUpAt(start);
        b.setActualReturnAt(end.plusHours(lateHours));
        bookings.save(b);
        payments.collectDeposit(b, b.getDepositAmount(), "CARD");

        Inspection pickupI = pickupInspection(b, v);
        Inspection returnI = new Inspection();
        returnI.setBooking(b);
        returnI.setType(InspectionType.RETURN);
        returnI.setFuelLevelPercent(Math.max(0, v.getFuelLevelPercent() - fuelDropPercent));
        returnI.setOdometer(v.getOdometer() + km);
        returnI.setNotes("Seeded return inspection");
        if (damage != null) {
            String[] parts = damage.split("\\|");
            DamageItem d = new DamageItem();
            d.setDescription(parts[0]);
            d.setCost(new BigDecimal(parts[1]));
            returnI.getDamages().add(d);
        }
        inspections.save(returnI);

        long billable = billing.billableDays(start, end);
        Invoice inv = billing.generateInvoice(new ChargeContext(b, v.getCategory(), pickupI, returnI, b.getActualReturnAt(), ret, billable));
        if (inv.getRefundAmount().signum() > 0) payments.refund(b, inv.getRefundAmount());
        if (inv.getBalanceDue().signum() > 0) payments.collectBalance(b, inv.getBalanceDue());

        v.setOdometer(v.getOdometer() + km);
        v.setBranch(ret);
        vehicles.save(v);
        return b;
    }

    private void feedback(Booking b, Customer c, int rating, String comment) {
        Feedback f = new Feedback();
        f.setBooking(b);
        f.setCustomer(c);
        f.setRating(rating);
        f.setCommentText(comment);
        feedbacks.save(f);
    }
}

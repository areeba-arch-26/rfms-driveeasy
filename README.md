# CRFMS - Car Rental & Fleet Management System (DriveEasy Rentals)

Working prototype for Assignment 5: Spring Boot backend, PostgreSQL (or H2) database, a Bootstrap + JavaScript frontend,
role based dashboards, simulated payments, reminders and CSV reports. It implements the SRS and design from Assignments 1 to 4.

## 1. Run it

You need **JDK 17 or newer** and **Maven 3.9+**. (IntelliJ IDEA / VS Code can also open the `pom.xml` and run `CrfmsApplication`.)

### Option A: PostgreSQL (the real database)
```bash
docker compose up -d                 # starts PostgreSQL 16 (db crfms, user crfms, password crfms)
mvn spring-boot:run
```
No Docker? Install PostgreSQL yourself, create database `crfms` with user/password `crfms`, or change `src/main/resources/application.yml`.

### Option B: zero setup (H2 file database, good for a quick demo)
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

Open **http://localhost:8080**. Tables are created automatically and the sample data is inserted on the first start
(`config/DataSeeder.java`). To reset the data: stop the app, drop the database (or delete the `data/` folder for H2) and start again.

### Demo accounts
| Role | Email | Password |
|---|---|---|
| Admin | admin@driveeasy.com | Admin@123 |
| Fleet manager | manager@driveeasy.com | Pass@123 |
| Branch staff (Peshawar) | staff.peshawar@driveeasy.com | Pass@123 |
| Branch staff (Islamabad / Lahore) | staff.islamabad@driveeasy.com / staff.lahore@driveeasy.com | Pass@123 |
| Driver | driver1@driveeasy.com (also driver2, driver3) | Pass@123 |
| Customer, approved, age 28 | ali@example.com | Pass@123 |
| Customer, approved, **under 21** | sara@example.com | Pass@123 |
| Customer, documents **pending** | omar@example.com | Pass@123 |
| Customer, approved, **expired licence** | hina@example.com | Pass@123 |

Run the unit tests with `mvn test`.

## 2. Requirement checklist (where each one lives)
| # | Requirement | Backend | Frontend page |
|---|---|---|---|
| 1 | Sign up, login, logout, 5 roles | `user/AuthController`, `config/SecurityConfig`, `user/User` + 5 subclasses | `#/login`, `#/signup` |
| 2 | Admin: branches, users, categories, rates | `branch/BranchController`, `user/UserAdminController`, `vehicle/CategoryController` | Branches, Users, Rates |
| 3 | Verification, under 21 / expired licence, blacklist | `user/VerificationService`, `booking/rules/*` | My Documents, Customers |
| 4 | Fleet CRUD + automatic status | `vehicle/VehicleService`, `vehicle/VehicleStatusService` | Vehicles |
| 5 | Search, book, deposit, cancel, no double booking | `vehicle/VehicleSearchService`, `booking/BookingService`, `booking/AvailabilityService`, `payment/*` | Search & Book, My Bookings |
| 6 | Driver assignment and trips | `booking/DriverAssignmentService` | Drivers, My Trips |
| 7 | Pickup photos, fuel, odometer, agreement | `inspection/RentalOperationsService.recordPickup / acceptAgreement` | Pickups, My Bookings |
| 8 | Return, billing, deposit deduction, refund, invoice | `inspection/RentalOperationsService.recordReturn`, `billing/*` | Returns, Invoice |
| 9 | Maintenance schedule, alerts, history | `maintenance/MaintenanceService` | Maintenance |
| 10 | In-app notifications and reminders | `notification/*` (`ReminderService` runs every 5 min) | bell icon, Notifications |
| 11 | Feedback and complaints | `feedback/FeedbackController` | My Bookings, Complaints |
| 12 | Dashboards and exportable reports | `report/DashboardService`, `report/ReportService` (CSV) | Dashboard |

## 3. Design rules applied (from Assignments 3 and 4)
See `docs/ARCHITECTURE.md` for the full map. Short version:
* **Modularity:** one package per module (user, vehicle, booking, billing, inspection, maintenance, notification, feedback, report, payment, storage).
* **Inheritance + polymorphism:** `User` -> `Customer, BranchStaff, Driver, FleetManager, Admin`; `ChargeCalculator` has seven implementations.
* **Open/Closed:** new charge = new `ChargeCalculator` class; new booking rule = new `BookingRule` class; new channel = new `Notifier` class. No existing class changes.
* **Single responsibility / cohesion:** `DocumentVerifier`, `AvailabilityService`, `BillingService`, `PaymentService`, `FileStorageService` each do one job.
* **Dependency inversion:** `BookingService` and `NotificationService` depend on interfaces (`BookingRule`, `Notifier`, `PaymentGateway`) that Spring injects through the constructor.
* **Low coupling:** `Booking` only links to Customer, Vehicle and two Branches. Invoice, Inspection and Agreement point to Booking, not the reverse.

## 4. Project layout
```
src/main/java/com/driveeasy/crfms/   backend (see table above)
src/main/resources/static/            frontend (index.html, js/, css/, vendor/ Bootstrap + Chart.js, works offline)
src/test/java/                        unit tests for pricing and booking rules
docs/                                 ARCHITECTURE.md, DEMO_SCRIPT.md
docker-compose.yml                    PostgreSQL
```
Uploaded photos are saved in the `uploads/` folder and served at `/files/...` (login required).

## 5. Notes and limits of the prototype
* Payment is **simulated** (`payment/SimulatedPaymentGateway`): no money moves.
* SMS is simulated by `notification/ConsoleNotifier` (it writes to the log). In-app alerts are real.
* CSRF protection is switched off because the API is used only by the bundled frontend; a real deployment should enable it.
* Pickup is allowed at any time once a booking is confirmed (easier to demo). Add a time window in `RentalOperationsService.recordPickup` if needed.

## 6. Troubleshooting
* `Connection refused` on start: PostgreSQL is not running (`docker compose up -d`) or use the `h2` profile.
* Port 8080 busy: set `server.port` in `application.yml`.
* Lombok errors in the IDE: install the Lombok plugin and enable annotation processing.

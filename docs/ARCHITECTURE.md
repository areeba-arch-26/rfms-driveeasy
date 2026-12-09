# Architecture and design principles map

## Request flow
Browser (static SPA) -> `/api/**` REST controller -> service -> repository (Spring Data JPA) -> database.
Controllers only translate HTTP to method calls and back. Business rules live in services and small rule/strategy classes.

## Packages (modules from Assignment 3)
| Package | Responsibility |
|---|---|
| `user` | accounts, roles, login, customer document verification |
| `branch` | branches |
| `vehicle` | categories and rates, fleet CRUD, search, automatic vehicle status |
| `booking` | bookings, booking rules, availability, driver assignment, agreement entity |
| `payment` | simulated payments (deposit, refund, balance) |
| `inspection` | pickup and return inspections, photos, damage, agreement acceptance |
| `billing` | invoice and the charge calculators |
| `maintenance` | schedules, alerts, history |
| `notification` | in-app alerts, reminders, notification channels |
| `feedback` | ratings and complaints |
| `report` | dashboards and CSV export |
| `storage`, `config`, `common` | file saving, security and seed data, shared helpers |

## Principles in the code
| Principle | Where |
|---|---|
| Abstraction | `BaseEntity` (id, created time), DTO records (`*Dtos.java`) expose only what the UI needs, entities keep private fields |
| Inheritance | `User` (abstract) with 5 subclasses (single table, discriminator `user_role`) |
| Polymorphism | `User.getRole()`, `ChargeCalculator.calculate()`, `Notifier.send()`, `BookingRule.check()` |
| SRP / cohesion | `DocumentVerifier` (CNIC, licence, age), `AvailabilityService` (is it free?), `FileStorageService`, `PaymentService`, `BillingService` |
| OCP | Add a Toll Tax charge by creating `billing/calculators/TollTaxCalculator implements ChargeCalculator` with `@Component`. `BillingService` is unchanged because Spring injects the whole list |
| LSP | Driver-only categories are a data rule (`VehicleCategory.driverOnly`) checked by `DriverOnlyCategoryRule`, so no vehicle subtype fakes an operation |
| ISP | Small interfaces: `Notifier`, `PaymentGateway`, `BookingRule`, `ChargeCalculator` each have one method |
| DIP | `BookingService(List<BookingRule>, ...)`, `NotificationService(List<Notifier>)`, `PaymentService(PaymentGateway)`: constructors receive abstractions |
| Low coupling | `Booking` links only to Customer, Vehicle, pickup Branch, return Branch. Invoice, Inspection, RentalAgreement, DriverAssignment point to Booking |
| Composition | `Invoice` owns `InvoiceLine`; `Inspection` owns photos and `DamageItem`s (deleted with their parent) |

## Business rules at a glance
* **Double booking:** `BookingService.create` locks the vehicle row (`VehicleRepository.lockById`, pessimistic write lock) and then asks `AvailabilityService`. Two customers cannot both pass the check.
* **Vehicle status:** never typed by hand. `VehicleStatusService.refresh` derives it after every change: maintenance in progress -> UNDER_MAINTENANCE, picked-up booking -> RENTED, confirmed booking -> BOOKED, else AVAILABLE.
* **Self-drive eligibility:** `SelfDriveEligibilityRule` (age >= 21 on pickup day, licence valid on the return date). `CustomerEligibilityRule` blocks unverified or blacklisted customers.
* **Billing:** days = started 24 h blocks (min 1). Rent, driver, other-branch fee, late fine per started hour, fuel shortfall (litres x price), extra km above the free km per day, damage lines. Bill is taken from the deposit; the rest is refunded, or the shortfall is collected at the counter.
* **Cancellation:** full deposit refund if more than 24 h before pickup, otherwise 20% is kept.
* **Maintenance:** a vehicle with a service scheduled inside the booking dates, or already in the workshop, is not searchable or bookable. A service cannot be scheduled on a date when the vehicle is booked.
* **Reminders:** `ReminderService` (every 5 min and on demand from the dashboard) sends pickup reminders (24 h before), return reminders (24 h before), late-return alerts, and maintenance-due alerts.

## Data model (main tables)
users (single table), branches, vehicle_categories, vehicles (+vehicle_photos), bookings, driver_assignments, rental_agreements, inspections (+inspection_photos, inspection_damages), invoices, invoice_lines, payments, maintenance_records, notifications, feedback, complaints.

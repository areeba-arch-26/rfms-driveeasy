# Demo video script (target 4 min 30 s, limit 5 min)

Record the screen with voice. Have the app running and logged out. Use the demo accounts from the README.

| Time | What to show | What to say (short) |
|---|---|---|
| 0:00-0:25 | Title, README layout | "CRFMS for DriveEasy Rentals. Spring Boot backend, PostgreSQL, Bootstrap frontend. Built from our SRS and design of Assignments 1 to 4." |
| 0:25-1:00 | Login as **ali** -> My Documents (approved) -> Search with dates, filters, "with driver" off -> open a result | "Customers search by city, branch, category, price, transmission, with live availability." |
| 1:00-1:30 | Book it: choose different return branch, pay deposit (simulated) -> My Bookings; try booking the same car again as another customer (open a private window as **hina**) | "The vehicle row is locked, so it cannot be double booked." (Show the error.) Show **sara** (under 21) getting the self-drive error. |
| 1:30-2:00 | Login **staff.peshawar** -> Customers: approve **omar**; blacklist demo | "Staff verify documents, approve, reject or blacklist." |
| 2:00-2:40 | Staff -> Pickups -> record pickup with photos, fuel, odometer -> back as **ali**: accept the digital agreement | "Pickup creates the inspection and the agreement. The rental starts when the customer accepts." |
| 2:40-3:15 | Staff -> Returns -> record return with damage and low fuel -> invoice shown with deposit deduction and refund | "BillingService asks every ChargeCalculator for its lines. Late fine, fuel, mileage, damage are separate classes." |
| 3:15-3:40 | **manager** -> Drivers: assign a driver; **driver1** -> My Trips -> start; Maintenance: due alert, schedule, start, complete | "Vehicle status changes automatically: Booked, Rented, Under maintenance." |
| 3:40-4:05 | **admin** dashboard: revenue per branch, late rentals, most rented, fleet usage, export CSV; Rates page; bell notifications | "Dashboards per role and exportable reports." |
| 4:05-4:30 | Code: `billing/ChargeCalculator` + one calculator, `booking/rules/BookingRule`, `notification/Notifier` | "Open/closed and dependency inversion: a new charge, rule or channel is a new class; existing classes do not change." |

Explain 2 to 4 modules in the code part (suggestions): **billing**, **booking rules + availability**, **notification**, **vehicle status**.
Each group member should be able to explain one module. Upload the video to Google Drive and set sharing to "Anyone with the link can view".

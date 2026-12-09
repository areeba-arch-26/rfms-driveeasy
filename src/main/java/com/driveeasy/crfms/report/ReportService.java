package com.driveeasy.crfms.report;

import com.driveeasy.crfms.billing.Invoice;
import com.driveeasy.crfms.billing.InvoiceRepository;
import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.booking.BookingRepository;
import com.driveeasy.crfms.common.ApiException;
import com.driveeasy.crfms.maintenance.MaintenanceRecord;
import com.driveeasy.crfms.maintenance.MaintenanceRepository;
import com.driveeasy.crfms.vehicle.Vehicle;
import com.driveeasy.crfms.vehicle.VehicleRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/** Requirement 12: reports that can be exported (CSV opens in Excel). */
@Service
public class ReportService {
    private final InvoiceRepository invoices;
    private final BookingRepository bookings;
    private final VehicleRepository vehicles;
    private final MaintenanceRepository maintenance;

    public ReportService(InvoiceRepository invoices, BookingRepository bookings, VehicleRepository vehicles, MaintenanceRepository maintenance) {
        this.invoices = invoices;
        this.bookings = bookings;
        this.vehicles = vehicles;
        this.maintenance = maintenance;
    }

    public String csv(String type) {
        return switch (type) {
            case "revenue" -> revenue();
            case "bookings" -> bookingsCsv();
            case "invoices" -> invoicesCsv();
            case "fleet" -> fleet();
            case "maintenance" -> maintenanceCsv();
            default -> throw ApiException.notFound("Unknown report: " + type);
        };
    }

    private String revenue() {
        StringBuilder sb = new StringBuilder("Branch,Revenue\n");
        for (Object[] row : invoices.revenueByBranch()) sb.append(cell(row[0])).append(',').append(cell(row[1])).append('\n');
        return sb.toString();
    }

    private String bookingsCsv() {
        StringBuilder sb = new StringBuilder("Booking,Customer,Vehicle,Pickup branch,Return branch,Start,End,Status,With driver,Estimated rent,Deposit\n");
        for (Booking b : bookings.findAllByOrderByStartAtDesc()) {
            sb.append(row(b.getId(), b.getCustomer().getName(), b.getVehicle().displayName(), b.getPickupBranch().getName(),
                    b.getReturnBranch().getName(), b.getStartAt(), b.getEndAt(), b.getStatus(), b.isWithDriver(),
                    b.getEstimatedRent(), b.getDepositAmount()));
        }
        return sb.toString();
    }

    private String invoicesCsv() {
        StringBuilder sb = new StringBuilder("Invoice,Booking,Customer,Total,Deposit applied,Refund,Balance paid,Issued\n");
        for (Invoice i : invoices.findAll()) {
            sb.append(row(i.getInvoiceNumber(), i.getBooking().getId(), i.getBooking().getCustomer().getName(), i.getSubtotal(),
                    i.getDepositApplied(), i.getRefundAmount(), i.getBalanceDue(), i.getCreatedAt()));
        }
        return sb.toString();
    }

    private String fleet() {
        StringBuilder sb = new StringBuilder("Registration,Make,Model,Category,Branch,Status,Odometer,Next service km,Next service date\n");
        for (Vehicle v : vehicles.findByActiveTrueOrderByRegistrationNoAsc()) {
            sb.append(row(v.getRegistrationNo(), v.getMake(), v.getModel(), v.getCategory().getName(), v.getBranch().getName(),
                    v.getStatus(), v.getOdometer(), v.getNextServiceKm(), v.getNextServiceDate()));
        }
        return sb.toString();
    }

    private String maintenanceCsv() {
        StringBuilder sb = new StringBuilder("Vehicle,Type,Status,Scheduled,Completed,Odometer,Cost,Notes\n");
        for (MaintenanceRecord m : maintenance.findAllByOrderByScheduledDateDesc()) {
            sb.append(row(m.getVehicle().displayName(), m.getType(), m.getStatus(), m.getScheduledDate(), m.getCompletedDate(),
                    m.getOdometerAtService(), m.getCost(), m.getNotes()));
        }
        return sb.toString();
    }

    private String row(Object... values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(cell(values[i]));
        }
        return sb.append('\n').toString();
    }

    private String cell(Object v) {
        if (v == null) return "";
        String s = String.valueOf(v);
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) return "\"" + s.replace("\"", "\"\"") + "\"";
        return s;
    }
}

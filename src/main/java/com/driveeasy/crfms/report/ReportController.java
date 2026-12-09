package com.driveeasy.crfms.report;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyRole('FLEET_MANAGER','ADMIN')")
public class ReportController {
    private final ReportService service;

    public ReportController(ReportService service) { this.service = service; }

    /** type = revenue | bookings | invoices | fleet | maintenance */
    @GetMapping("/csv/{type}")
    public ResponseEntity<byte[]> csv(@PathVariable String type) {
        byte[] body = ("\uFEFF" + service.csv(type)).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"crfms-" + type + "-report.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(body);
    }
}

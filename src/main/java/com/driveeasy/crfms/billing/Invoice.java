package com.driveeasy.crfms.billing;

import com.driveeasy.crfms.booking.Booking;
import com.driveeasy.crfms.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Composition: the invoice owns its lines. Lines are saved and deleted with the invoice. */
@Entity
@Table(name = "invoices")
@Getter
@Setter
@NoArgsConstructor
public class Invoice extends BaseEntity {
    @OneToOne(optional = false)
    private Booking booking;
    @Column(unique = true)
    private String invoiceNumber;
    private BigDecimal subtotal = BigDecimal.ZERO;
    private BigDecimal depositApplied = BigDecimal.ZERO;
    private BigDecimal refundAmount = BigDecimal.ZERO;
    private BigDecimal balanceDue = BigDecimal.ZERO;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<InvoiceLine> lines = new ArrayList<>();

    public void addLine(String type, String description, BigDecimal amount) {
        InvoiceLine l = new InvoiceLine();
        l.setInvoice(this);
        l.setLineType(type);
        l.setDescription(description);
        l.setAmount(amount);
        lines.add(l);
    }
}

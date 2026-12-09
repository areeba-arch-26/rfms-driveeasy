package com.driveeasy.crfms.billing;

import com.driveeasy.crfms.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "invoice_lines")
@Getter
@Setter
@NoArgsConstructor
public class InvoiceLine extends BaseEntity {
    @ManyToOne(optional = false)
    private Invoice invoice;
    private String lineType;
    private String description;
    private BigDecimal amount;
}

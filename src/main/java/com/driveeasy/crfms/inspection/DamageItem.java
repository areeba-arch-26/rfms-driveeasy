package com.driveeasy.crfms.inspection;

import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** One damage found at return. It belongs to its Inspection (composition) and has no table of its own life. */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class DamageItem {
    private String description;
    private BigDecimal cost = BigDecimal.ZERO;
}

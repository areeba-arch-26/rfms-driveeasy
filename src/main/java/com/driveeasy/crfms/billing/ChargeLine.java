package com.driveeasy.crfms.billing;

import java.math.BigDecimal;

/** One priced line produced by a ChargeCalculator. */
public record ChargeLine(String type, String description, BigDecimal amount) {}

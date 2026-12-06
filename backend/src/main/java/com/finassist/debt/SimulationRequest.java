package com.finassist.debt;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

import java.math.BigDecimal;

public record SimulationRequest(
        @DecimalMin("0.00") @Digits(integer = 13, fraction = 2) BigDecimal extraMonthly
) {
}

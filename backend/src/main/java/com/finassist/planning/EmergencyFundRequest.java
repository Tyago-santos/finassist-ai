package com.finassist.planning;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record EmergencyFundRequest(
        @Min(1) @Max(24) int months,
        @NotNull @DecimalMin("0.00") @Digits(integer = 13, fraction = 2) BigDecimal savedAmount
) {
}

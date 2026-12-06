package com.finassist.budget;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record BudgetRequest(
        @NotNull UUID categoryId,
        @NotNull LocalDate referenceMonth,
        @NotNull @DecimalMin("0.01") @Digits(integer = 13, fraction = 2) BigDecimal limitAmount,
        boolean alert50,
        boolean alert80,
        boolean alert100
) {
}

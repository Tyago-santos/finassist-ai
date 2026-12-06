package com.finassist.debt;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DebtRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 120) String creditor,
        @NotNull @DecimalMin("0.01") @Digits(integer = 13, fraction = 2) BigDecimal originalAmount,
        @NotNull @DecimalMin("0.00") @Digits(integer = 13, fraction = 2) BigDecimal outstandingAmount,
        @DecimalMin("0.00") @Digits(integer = 5, fraction = 4) BigDecimal interestRate,
        @Min(1) int installments,
        @DecimalMin("0.00") @Digits(integer = 13, fraction = 2) BigDecimal installmentAmount,
        LocalDate dueDate,
        DebtStatus status
) {
}

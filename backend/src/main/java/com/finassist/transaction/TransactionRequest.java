package com.finassist.transaction;

import com.finassist.shared.domain.FinancialType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionRequest(
        @NotNull UUID accountId,
        @NotNull UUID categoryId,
        @NotBlank @Size(max = 180) String description,
        @NotNull @DecimalMin(value = "0.01", message = "O valor deve ser maior que zero")
        @Digits(integer = 13, fraction = 2) BigDecimal amount,
        @NotNull FinancialType type,
        @NotNull LocalDate date,
        @Size(max = 1000) String notes,
        TransactionStatus status
) {
}

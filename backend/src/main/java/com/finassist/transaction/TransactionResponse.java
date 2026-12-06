package com.finassist.transaction;

import com.finassist.shared.domain.FinancialType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record TransactionResponse(
        UUID id,
        String description,
        BigDecimal amount,
        FinancialType type,
        LocalDate date,
        TransactionStatus status,
        String notes,
        UUID accountId,
        String accountName,
        UUID categoryId,
        String categoryName,
        String categoryColor,
        String categoryIcon,
        Instant createdAt
) {
}

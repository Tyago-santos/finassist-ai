package com.finassist.ai.dto;

import com.finassist.shared.domain.FinancialType;

import java.math.BigDecimal;
import java.util.UUID;

public record ClassificationSuggestion(
        FinancialType type,
        UUID categoryId,
        String categoryName,
        String description,
        BigDecimal amount,
        double confidence,
        String explanation
) {
}

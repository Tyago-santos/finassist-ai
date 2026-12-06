package com.finassist.budget;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record BudgetResponse(
        UUID id,
        UUID categoryId,
        String categoryName,
        String categoryColor,
        String categoryIcon,
        LocalDate referenceMonth,
        BigDecimal limitAmount,
        BigDecimal usedAmount,
        BigDecimal availableAmount,
        BigDecimal usagePercentage,
        String alertLevel,
        List<Integer> alertsTriggered,
        boolean alert50,
        boolean alert80,
        boolean alert100
) {
}

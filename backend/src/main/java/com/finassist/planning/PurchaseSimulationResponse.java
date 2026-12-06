package com.finassist.planning;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PurchaseSimulationResponse(
        UUID planId,
        String name,
        BigDecimal amount,
        int installments,
        BigDecimal installmentAmount,
        BigDecimal monthlyIncome,
        BigDecimal impactPercentage,
        int monthsToSave,
        LocalDate targetDate,
        boolean feasible,
        String message
) {
}

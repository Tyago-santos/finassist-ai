package com.finassist.goal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record GoalResponse(
        UUID id,
        String name,
        String description,
        BigDecimal targetAmount,
        BigDecimal savedAmount,
        BigDecimal remainingAmount,
        BigDecimal progressPercentage,
        BigDecimal monthlyRequired,
        LocalDate deadline,
        GoalStatus status
) {
}

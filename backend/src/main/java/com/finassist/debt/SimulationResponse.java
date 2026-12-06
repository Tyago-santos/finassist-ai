package com.finassist.debt;

import java.math.BigDecimal;

public record SimulationResponse(
        boolean feasible,
        int months,
        BigDecimal totalPaid,
        BigDecimal totalInterest,
        BigDecimal monthlyPayment,
        String message
) {
}

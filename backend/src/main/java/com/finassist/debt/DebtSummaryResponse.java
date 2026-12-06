package com.finassist.debt;

import java.math.BigDecimal;
import java.util.List;

public record DebtSummaryResponse(
        BigDecimal totalOriginal,
        BigDecimal totalOutstanding,
        BigDecimal totalPaid,
        BigDecimal monthlyCommitment,
        int activeDebts,
        List<DebtResponse> debts
) {
}

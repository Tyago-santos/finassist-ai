package com.finassist.journal;

import java.math.BigDecimal;

public record JournalAnalysisResponse(
        long plannedCount,
        long unplannedCount,
        BigDecimal plannedAmount,
        BigDecimal unplannedAmount
) {
}

package com.finassist.planning;

import com.finassist.dashboard.DashboardResponse;

import java.math.BigDecimal;
import java.util.List;

public record EmergencyFundResponse(
        BigDecimal monthlyEssentialAverage,
        int desiredMonths,
        BigDecimal targetAmount,
        BigDecimal savedAmount,
        BigDecimal remainingAmount,
        BigDecimal progressPercentage,
        BigDecimal monthsCovered,
        List<DashboardResponse.CategorySlice> essentialCategories
) {
}

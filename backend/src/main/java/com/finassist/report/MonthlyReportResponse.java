package com.finassist.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record MonthlyReportResponse(
        LocalDate month,
        String label,
        BigDecimal income,
        BigDecimal expense,
        BigDecimal result,
        BigDecimal savingsRate,
        long transactionCount,
        BigDecimal previousIncome,
        BigDecimal previousExpense,
        BigDecimal incomeChangePercentage,
        BigDecimal expenseChangePercentage,
        List<CategoryReportRow> categories
) {
}

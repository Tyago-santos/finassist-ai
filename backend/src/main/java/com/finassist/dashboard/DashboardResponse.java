package com.finassist.dashboard;

import com.finassist.budget.BudgetResponse;
import com.finassist.goal.GoalResponse;
import com.finassist.transaction.TransactionResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(
        String periodLabel,
        LocalDate from,
        LocalDate to,
        DashboardTotals totals,
        List<MonthlyPoint> evolution,
        List<CategorySlice> expensesByCategory,
        List<TransactionResponse> recentTransactions,
        List<GoalResponse> goals,
        List<BudgetResponse> budgetAlerts,
        String assistantSuggestion
) {
    public record DashboardTotals(
            BigDecimal totalBalance,
            BigDecimal balanceChangePercentage,
            BigDecimal monthIncome,
            BigDecimal incomeChangePercentage,
            BigDecimal monthExpense,
            BigDecimal expenseChangePercentage,
            BigDecimal monthResult,
            BigDecimal resultChangePercentage,
            BigDecimal committedPercentage,
            BigDecimal savingsPercentage
    ) {
    }

    public record MonthlyPoint(
            String key,
            String label,
            BigDecimal income,
            BigDecimal expense,
            BigDecimal balance
    ) {
    }

    public record CategorySlice(
            String categoryId,
            String name,
            String color,
            String icon,
            BigDecimal total,
            BigDecimal percentage
    ) {
    }
}

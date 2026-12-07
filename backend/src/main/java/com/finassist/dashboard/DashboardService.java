package com.finassist.dashboard;

import com.finassist.account.Account;
import com.finassist.account.AccountRepository;
import com.finassist.account.AccountService;
import com.finassist.budget.BudgetResponse;
import com.finassist.budget.BudgetService;
import com.finassist.category.Category;
import com.finassist.category.CategoryRepository;
import com.finassist.goal.GoalResponse;
import com.finassist.goal.GoalService;
import com.finassist.shared.domain.FinancialType;
import com.finassist.shared.security.CurrentUser;
import com.finassist.transaction.TransactionRepository;
import com.finassist.transaction.TransactionResponse;
import com.finassist.transaction.TransactionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private final AccountRepository accountRepository;
    private final AccountService accountService;
    private final TransactionRepository transactionRepository;
    private final TransactionService transactionService;
    private final CategoryRepository categoryRepository;
    private final GoalService goalService;
    private final BudgetService budgetService;
    private final CurrentUser currentUser;

    public DashboardService(AccountRepository accountRepository,
                            AccountService accountService,
                            TransactionRepository transactionRepository,
                            TransactionService transactionService,
                            CategoryRepository categoryRepository,
                            GoalService goalService,
                            BudgetService budgetService,
                            CurrentUser currentUser) {
        this.accountRepository = accountRepository;
        this.accountService = accountService;
        this.transactionRepository = transactionRepository;
        this.transactionService = transactionService;
        this.categoryRepository = categoryRepository;
        this.goalService = goalService;
        this.budgetService = budgetService;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public DashboardResponse build(LocalDate month, int evolutionMonths) {
        UUID userId = currentUser.id();
        LocalDate reference = month == null ? LocalDate.now().withDayOfMonth(1)
                : month.withDayOfMonth(1);
        LocalDate from = reference;
        LocalDate to = reference.withDayOfMonth(reference.lengthOfMonth());
        int months = Math.min(Math.max(evolutionMonths, 1), 12);

        List<Account> accounts = accountRepository.findByUserIdAndArchivedFalseOrderByNameAsc(userId);
        BigDecimal initialBalance = accounts.stream().map(Account::getInitialBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalIncome = transactionRepository.sumByUserAndType(userId, FinancialType.INCOME);
        BigDecimal totalExpense = transactionRepository.sumByUserAndType(userId, FinancialType.EXPENSE);
        BigDecimal totalBalance = initialBalance.add(totalIncome).subtract(totalExpense);

        BigDecimal income = sum(userId, FinancialType.INCOME, from, to);
        BigDecimal expense = sum(userId, FinancialType.EXPENSE, from, to);
        BigDecimal result = income.subtract(expense);

        LocalDate prevFrom = reference.minusMonths(1);
        LocalDate prevTo = prevFrom.withDayOfMonth(prevFrom.lengthOfMonth());
        BigDecimal prevIncome = sum(userId, FinancialType.INCOME, prevFrom, prevTo);
        BigDecimal prevExpense = sum(userId, FinancialType.EXPENSE, prevFrom, prevTo);
        BigDecimal prevResult = prevIncome.subtract(prevExpense);

        BigDecimal prevBalance = initialBalance
                .add(transactionRepository.sumByUserAndTypeUntil(userId, FinancialType.INCOME, prevTo))
                .subtract(transactionRepository.sumByUserAndTypeUntil(userId, FinancialType.EXPENSE, prevTo));

        BigDecimal committed = percentage(expense, income);
        BigDecimal savings = percentage(result, income);

        DashboardResponse.DashboardTotals totals = new DashboardResponse.DashboardTotals(
                totalBalance, percentage(totalBalance.subtract(prevBalance), prevBalance),
                income, percentage(income.subtract(prevIncome), prevIncome),
                expense, percentage(expense.subtract(prevExpense), prevExpense),
                result, percentage(result.subtract(prevResult), prevResult),
                committed, savings);

        List<DashboardResponse.MonthlyPoint> evolution = new ArrayList<>();
        for (int i = months - 1; i >= 0; i--) {
            LocalDate start = reference.minusMonths(i);
            LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
            BigDecimal monthIncome = sum(userId, FinancialType.INCOME, start, end);
            BigDecimal monthExpense = sum(userId, FinancialType.EXPENSE, start, end);
            BigDecimal balance = initialBalance
                    .add(transactionRepository.sumByUserAndTypeUntil(userId, FinancialType.INCOME, end))
                    .subtract(transactionRepository.sumByUserAndTypeUntil(userId, FinancialType.EXPENSE, end));
            String label = start.getMonth().getDisplayName(TextStyle.SHORT, PT_BR).replace(".", "");
            label = label.substring(0, 1).toUpperCase(PT_BR) + label.substring(1);
            evolution.add(new DashboardResponse.MonthlyPoint(start.format(DateTimeFormatter.ofPattern("yyyy-MM")),
                    label, monthIncome, monthExpense, balance));
        }

        List<TransactionRepository.CategoryTotal> categoryTotals =
                transactionRepository.sumByCategory(userId, FinancialType.EXPENSE, from, to);
        Map<UUID, Category> categoryMap = categoryRepository.findAllById(
                        categoryTotals.stream().map(TransactionRepository.CategoryTotal::getCategoryId)
                                .filter(java.util.Objects::nonNull).toList())
                .stream().collect(Collectors.toMap(Category::getId, Function.identity()));

        List<DashboardResponse.CategorySlice> slices = categoryTotals.stream()
                .filter(item -> item.getTotal() != null && item.getTotal().signum() > 0)
                .map(item -> {
                    Category category = item.getCategoryId() == null ? null : categoryMap.get(item.getCategoryId());
                    return new DashboardResponse.CategorySlice(
                            item.getCategoryId() == null ? null : item.getCategoryId().toString(),
                            category == null ? "Sem categoria" : category.getName(),
                            category == null ? "#8ba39a" : category.getColor(),
                            category == null ? "more-horizontal" : category.getIcon(),
                            item.getTotal(), percentage(item.getTotal(), expense));
                }).toList();

        List<TransactionResponse> recent = transactionService.search(null, null, null, null,
                null, null, null, 0, 5, "date,desc").content();

        List<GoalResponse> goals = goalService.list().stream()
                .filter(goal -> goal.status() == com.finassist.goal.GoalStatus.ACTIVE)
                .limit(3).toList();

        List<BudgetResponse> alerts = budgetService.list(reference).stream()
                .filter(budget -> !"OK".equals(budget.alertLevel()))
                .toList();

        String suggestion = buildSuggestion(expense, income, slices, alerts);

        return new DashboardResponse(reference.format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", PT_BR)),
                from, to, totals, evolution, slices, recent, goals, alerts, suggestion);
    }

    private String buildSuggestion(BigDecimal expense, BigDecimal income,
                                   List<DashboardResponse.CategorySlice> slices,
                                   List<BudgetResponse> alerts) {
        if (!alerts.isEmpty()) {
            BudgetResponse top = alerts.get(0);
            return "O orçamento de " + top.categoryName() + " já usou " + top.usagePercentage()
                    + "% do limite. Vale revisar os próximos gastos dessa categoria.";
        }
        if (slices.isEmpty()) {
            return "Registre suas primeiras movimentações para receber análises personalizadas do Agente Fin.";
        }
        DashboardResponse.CategorySlice top = slices.get(0);
        if (income.signum() > 0 && expense.compareTo(income) > 0) {
            return "Suas despesas superaram as receitas neste mês. O maior gasto foi com "
                    + top.name() + " (" + top.percentage() + "%).";
        }
        return "Seu maior gasto no mês é " + top.name() + ", com " + top.percentage()
                + "% das despesas. O Agente Fin pode simular quanto você economizaria reduzindo esse valor.";
    }

    private BigDecimal sum(UUID userId, FinancialType type, LocalDate from, LocalDate to) {
        return transactionRepository.sumByUserAndTypeAndPeriod(userId, type, from, to);
    }

    private BigDecimal percentage(BigDecimal part, BigDecimal total) {
        if (total == null || total.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return part.multiply(BigDecimal.valueOf(100)).divide(total, 1, RoundingMode.HALF_UP);
    }
}

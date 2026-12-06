package com.finassist.ai.tools;

import com.finassist.budget.BudgetResponse;
import com.finassist.budget.BudgetService;
import com.finassist.dashboard.DashboardResponse;
import com.finassist.dashboard.DashboardService;
import com.finassist.debt.DebtService;
import com.finassist.debt.DebtSummaryResponse;
import com.finassist.goal.GoalResponse;
import com.finassist.goal.GoalService;
import com.finassist.shared.domain.FinancialType;
import com.finassist.shared.security.CurrentUser;
import com.finassist.subscription.SubscriptionResponse;
import com.finassist.subscription.SubscriptionService;
import com.finassist.transaction.TransactionRepository;
import com.finassist.transaction.TransactionService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class FinancialTools {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private final DashboardService dashboardService;
    private final TransactionRepository transactionRepository;
    private final TransactionService transactionService;
    private final BudgetService budgetService;
    private final GoalService goalService;
    private final SubscriptionService subscriptionService;
    private final DebtService debtService;
    private final CurrentUser currentUser;

    public FinancialTools(DashboardService dashboardService,
                          TransactionRepository transactionRepository,
                          TransactionService transactionService,
                          BudgetService budgetService,
                          GoalService goalService,
                          SubscriptionService subscriptionService,
                          DebtService debtService,
                          CurrentUser currentUser) {
        this.dashboardService = dashboardService;
        this.transactionRepository = transactionRepository;
        this.transactionService = transactionService;
        this.budgetService = budgetService;
        this.goalService = goalService;
        this.subscriptionService = subscriptionService;
        this.debtService = debtService;
        this.currentUser = currentUser;
    }

    @Tool(description = "Retorna o resumo financeiro do mês: receitas, despesas, resultado, saldo total e percentual da renda comprometida.")
    @Transactional(readOnly = true)
    public Summary getFinancialSummary(
            @ToolParam(required = false, description = "Mês no formato YYYY-MM. Omita para o mês atual.") String month) {
        DashboardResponse dashboard = dashboardService.build(parseMonth(month), 6);
        DashboardResponse.DashboardTotals totals = dashboard.totals();
        return new Summary(dashboard.periodLabel(), totals.monthIncome(), totals.monthExpense(),
                totals.monthResult(), totals.totalBalance(), totals.committedPercentage());
    }

    @Tool(description = "Lista as despesas agrupadas por categoria no mês informado, com valor e percentual do total.")
    @Transactional(readOnly = true)
    public List<CategoryExpense> getExpensesByCategory(
            @ToolParam(required = false, description = "Mês no formato YYYY-MM. Omita para o mês atual.") String month) {
        return dashboardService.build(parseMonth(month), 6).expensesByCategory().stream()
                .map(slice -> new CategoryExpense(slice.name(), slice.total(), slice.percentage()))
                .toList();
    }

    @Tool(description = "Lista as movimentações do mês informado, com data, descrição, tipo, categoria e valor.")
    @Transactional(readOnly = true)
    public List<TransactionView> getMonthlyTransactions(
            @ToolParam(required = false, description = "Mês no formato YYYY-MM. Omita para o mês atual.") String month) {
        LocalDate start = parseMonth(month);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        return transactionService.search(start, end, null, null, null, null, null, 0, 100, "date,desc")
                .content().stream()
                .map(t -> new TransactionView(t.date().toString(), t.description(), t.type().name(),
                        t.categoryName(), t.amount()))
                .toList();
    }

    @Tool(description = "Compara as despesas do mês informado com o mês anterior e retorna a variação percentual.")
    @Transactional(readOnly = true)
    public Comparison compareMonthlyExpenses(
            @ToolParam(required = false, description = "Mês no formato YYYY-MM. Omita para o mês atual.") String month) {
        LocalDate start = parseMonth(month);
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        LocalDate prevStart = start.minusMonths(1);
        LocalDate prevEnd = prevStart.withDayOfMonth(prevStart.lengthOfMonth());
        UUID userId = currentUser.id();
        BigDecimal current = transactionRepository.sumByUserAndTypeAndPeriod(
                userId, FinancialType.EXPENSE, start, end);
        BigDecimal previous = transactionRepository.sumByUserAndTypeAndPeriod(
                userId, FinancialType.EXPENSE, prevStart, prevEnd);
        BigDecimal change = previous.signum() == 0 ? BigDecimal.ZERO
                : current.subtract(previous).multiply(BigDecimal.valueOf(100))
                .divide(previous, 1, RoundingMode.HALF_UP);
        return new Comparison(label(start), label(prevStart), current, previous, change);
    }

    @Tool(description = "Retorna a situação dos orçamentos do mês, com limite, utilizado, disponível e alertas.")
    @Transactional(readOnly = true)
    public List<BudgetView> getBudgetStatus(
            @ToolParam(required = false, description = "Mês no formato YYYY-MM. Omita para o mês atual.") String month) {
        return budgetService.list(parseMonth(month)).stream()
                .map(b -> new BudgetView(b.categoryName(), b.limitAmount(), b.usedAmount(),
                        b.availableAmount(), b.usagePercentage(), b.alertLevel(), b.alertsTriggered()))
                .toList();
    }

    @Tool(description = "Consulta as metas financeiras do usuário com progresso, valor restante e valor mensal necessário.")
    @Transactional(readOnly = true)
    public List<GoalView> getFinancialGoals() {
        return goalService.list().stream()
                .map(g -> new GoalView(g.name(), g.targetAmount(), g.savedAmount(), g.remainingAmount(),
                        g.progressPercentage(), g.monthlyRequired(), g.deadline() == null ? null : g.deadline().toString(),
                        g.status().name()))
                .toList();
    }

    @Tool(description = "Retorna as despesas recorrentes e assinaturas ativas, com custo mensal e anual.")
    @Transactional(readOnly = true)
    public RecurringView getRecurringExpenses() {
        List<SubscriptionResponse> active = subscriptionService.list().stream()
                .filter(s -> s.status() == com.finassist.subscription.SubscriptionStatus.ACTIVE).toList();
        BigDecimal monthly = active.stream().map(SubscriptionResponse::monthlyCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal annual = active.stream().map(SubscriptionResponse::annualCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new RecurringView(monthly, annual, active.size(),
                active.stream().map(s -> s.name() + ": " + s.monthlyCost()).toList());
    }

    @Tool(description = "Resume as dívidas ativas: saldo devedor total, compromisso mensal e quantidade de dívidas.")
    @Transactional(readOnly = true)
    public DebtView getDebtSummary() {
        DebtSummaryResponse summary = debtService.summary();
        return new DebtView(summary.totalOutstanding(), summary.monthlyCommitment(), summary.activeDebts());
    }

    @Tool(description = "Simula quanto o usuário consegue economizar por mês com base no resultado médio dos últimos três meses.")
    @Transactional(readOnly = true)
    public SavingsView simulateSavings(
            @ToolParam(description = "Valor mensal que o usuário deseja economizar") BigDecimal monthlyAmount) {
        BigDecimal target = monthlyAmount == null ? BigDecimal.ZERO : monthlyAmount;
        BigDecimal average = averageMonthlyResult();
        boolean feasible = average.signum() > 0 && target.compareTo(average) <= 0;
        BigDecimal six = target.multiply(BigDecimal.valueOf(6));
        BigDecimal twelve = target.multiply(BigDecimal.valueOf(12));
        String message = feasible
                ? "Com base no resultado médio de " + average + " por mês, a meta é possível."
                : "O valor desejado supera o resultado médio mensal de " + average
                + ". Vale ajustar o valor ou revisar despesas.";
        return new SavingsView(target, average, six, twelve, feasible, message);
    }

    @Tool(description = "Projeta o saldo financeiro para os próximos meses com base na média de receitas e despesas.")
    @Transactional(readOnly = true)
    public ForecastView getFinancialForecast(
            @ToolParam(description = "Quantidade de meses para a projeção, entre 1 e 24") Integer months) {
        int horizon = months == null ? 6 : Math.min(Math.max(months, 1), 24);
        LocalDate reference = LocalDate.now().withDayOfMonth(1);
        BigDecimal incomeTotal = BigDecimal.ZERO;
        BigDecimal expenseTotal = BigDecimal.ZERO;
        for (int i = 0; i < 3; i++) {
            LocalDate start = reference.minusMonths(i);
            LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
            incomeTotal = incomeTotal.add(transactionRepository.sumByUserAndTypeAndPeriod(
                    currentUser.id(), FinancialType.INCOME, start, end));
            expenseTotal = expenseTotal.add(transactionRepository.sumByUserAndTypeAndPeriod(
                    currentUser.id(), FinancialType.EXPENSE, start, end));
        }
        BigDecimal averageIncome = incomeTotal.divide(BigDecimal.valueOf(3), 2, RoundingMode.HALF_UP);
        BigDecimal averageExpense = expenseTotal.divide(BigDecimal.valueOf(3), 2, RoundingMode.HALF_UP);
        BigDecimal averageResult = averageIncome.subtract(averageExpense);
        BigDecimal currentBalance = getFinancialSummary(null).totalBalance();
        BigDecimal projected = currentBalance.add(averageResult.multiply(BigDecimal.valueOf(horizon)));
        return new ForecastView(horizon, averageIncome, averageExpense, averageResult, projected,
                "Projeção linear baseada na média dos últimos 3 meses. Não considera sazonalidade, novos compromissos ou juros.");
    }

    private BigDecimal averageMonthlyResult() {
        LocalDate reference = LocalDate.now().withDayOfMonth(1);
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < 3; i++) {
            LocalDate start = reference.minusMonths(i);
            LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
            total = total.add(transactionRepository.sumByUserAndTypeAndPeriod(
                            currentUser.id(), FinancialType.INCOME, start, end))
                    .subtract(transactionRepository.sumByUserAndTypeAndPeriod(
                            currentUser.id(), FinancialType.EXPENSE, start, end));
        }
        return total.divide(BigDecimal.valueOf(3), 2, RoundingMode.HALF_UP);
    }

    private LocalDate parseMonth(String month) {
        if (month == null || month.isBlank()) {
            return LocalDate.now().withDayOfMonth(1);
        }
        try {
            return YearMonth.parse(month.trim()).atDay(1);
        } catch (Exception ignored) {
            try {
                return LocalDate.parse(month.trim()).withDayOfMonth(1);
            } catch (Exception ex) {
                return LocalDate.now().withDayOfMonth(1);
            }
        }
    }

    private String label(LocalDate date) {
        return date.format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", PT_BR));
    }

    public record Summary(String period, BigDecimal income, BigDecimal expense, BigDecimal result,
                          BigDecimal totalBalance, BigDecimal committedPercentage) {
    }

    public record CategoryExpense(String category, BigDecimal total, BigDecimal percentage) {
    }

    public record TransactionView(String date, String description, String type, String category,
                                  BigDecimal amount) {
    }

    public record Comparison(String currentMonth, String previousMonth, BigDecimal currentExpense,
                             BigDecimal previousExpense, BigDecimal changePercentage) {
    }

    public record BudgetView(String category, BigDecimal limit, BigDecimal used, BigDecimal available,
                             BigDecimal percentage, String level, List<Integer> alerts) {
    }

    public record GoalView(String name, BigDecimal target, BigDecimal saved, BigDecimal remaining,
                           BigDecimal progressPercentage, BigDecimal monthlyRequired, String deadline,
                           String status) {
    }

    public record RecurringView(BigDecimal monthlyTotal, BigDecimal annualTotal, int activeCount,
                                List<String> items) {
    }

    public record DebtView(BigDecimal totalOutstanding, BigDecimal monthlyCommitment, int activeDebts) {
    }

    public record SavingsView(BigDecimal monthlyAmount, BigDecimal averageMonthlyResult,
                              BigDecimal projectedSixMonths, BigDecimal projectedTwelveMonths,
                              boolean feasible, String message) {
    }

    public record ForecastView(int months, BigDecimal averageIncome, BigDecimal averageExpense,
                               BigDecimal averageResult, BigDecimal projectedBalance, String assumption) {
    }
}

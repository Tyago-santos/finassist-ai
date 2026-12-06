package com.finassist.ai.service;

import com.finassist.ai.dto.AssistantReply;
import com.finassist.ai.tools.FinancialTools;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@ConditionalOnProperty(name = "finassist.ai.provider", havingValue = "rule-based", matchIfMissing = true)
public class RuleBasedAssistant implements AssistantEngine {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private final FinancialTools tools;

    public RuleBasedAssistant(FinancialTools tools) {
        this.tools = tools;
    }

    @Override
    public AssistantReply answer(String question) {
        String text = normalize(question);
        FinancialTools.Summary summary = tools.getFinancialSummary(null);
        List<String> used = new ArrayList<>();
        used.add("getFinancialSummary");

        if (contains(text, "orcamento", "limite", "estour")) {
            used.add("getBudgetStatus");
            return reply(budgetAnswer(), used, summary.period());
        }
        if (contains(text, "meta", "objetivo", "sonho")) {
            used.add("getFinancialGoals");
            return reply(goalsAnswer(), used, summary.period());
        }
        if (contains(text, "divida", "devo", "parcela", "quit")) {
            used.add("getDebtSummary");
            return reply(debtAnswer(), used, summary.period());
        }
        if (contains(text, "assinatura", "recorrente", "streaming", "mensalidade")) {
            used.add("getRecurringExpenses");
            return reply(recurringAnswer(), used, summary.period());
        }
        if (contains(text, "previsao", "prever", "projecao", "futuro", "proximos meses")) {
            used.add("getFinancialForecast");
            return reply(forecastAnswer(), used, summary.period());
        }
        if (contains(text, "economizar", "guardar", "poupar", "sobrar", "sobra")) {
            BigDecimal amount = extractAmount(question);
            if (amount != null) {
                used.add("simulateSavings");
                return reply(savingsSimulationAnswer(amount), used, summary.period());
            }
            used.add("getFinancialSummary");
            return reply(resultAnswer(summary), used, summary.period());
        }
        if (contains(text, "onde", "categoria", "gastando mais", "maior gasto", "mais gasto")) {
            used.add("getExpensesByCategory");
            return reply(categoryAnswer(summary), used, summary.period());
        }
        if (contains(text, "recebi", "receita", "ganhei", "entrou", "salario")) {
            used.add("getFinancialSummary");
            return reply(incomeAnswer(summary), used, summary.period());
        }
        if (contains(text, "gastei", "despesa", "gasto", "quanto")) {
            used.add("getExpensesByCategory");
            return reply(expenseAnswer(summary), used, summary.period());
        }
        if (contains(text, "resumo", "como estou", "situacao", "diagnostico", "ajuda")) {
            used.add("getExpensesByCategory");
            return reply(summaryAnswer(summary), used, summary.period());
        }
        used.add("getExpensesByCategory");
        return reply(summaryAnswer(summary) + "\n\n" + suggestions(), used, summary.period());
    }

    private String summaryAnswer(FinancialTools.Summary s) {
        StringBuilder sb = new StringBuilder();
        sb.append("Em ").append(s.period()).append(", você recebeu ").append(money(s.income()))
                .append(" e gastou ").append(money(s.expense()))
                .append(", com resultado de ").append(money(s.result())).append(".");
        sb.append(" Seu saldo total é ").append(money(s.totalBalance())).append(".");
        sb.append(" As despesas comprometem ").append(percent(s.committedPercentage()))
                .append(" da renda do mês.");
        List<FinancialTools.CategoryExpense> categories = tools.getExpensesByCategory(null);
        if (!categories.isEmpty()) {
            sb.append(" O maior gasto é ").append(categories.get(0).category())
                    .append(" (").append(percent(categories.get(0).percentage())).append(").");
        }
        return sb.toString();
    }

    private String expenseAnswer(FinancialTools.Summary s) {
        StringBuilder sb = new StringBuilder("Suas despesas em " + s.period() + " somam " + money(s.expense()) + ".");
        List<FinancialTools.CategoryExpense> categories = tools.getExpensesByCategory(null);
        if (!categories.isEmpty()) {
            sb.append(" As categorias com maior gasto são:");
            for (int i = 0; i < Math.min(5, categories.size()); i++) {
                var c = categories.get(i);
                sb.append("\n").append(i + 1).append(". ").append(c.category()).append(" — ")
                        .append(money(c.total())).append(" (").append(percent(c.percentage())).append(")");
            }
        }
        return sb.toString();
    }

    private String incomeAnswer(FinancialTools.Summary s) {
        return "Em " + s.period() + ", suas receitas somam " + money(s.income())
                + ". Com despesas de " + money(s.expense()) + ", o resultado do mês é "
                + money(s.result()) + ". Sua taxa de economia é de "
                + percent(s.income().signum() == 0 ? BigDecimal.ZERO
                : s.result().multiply(BigDecimal.valueOf(100)).divide(s.income(), 1, RoundingMode.HALF_UP))
                + " da renda.";
    }

    private String resultAnswer(FinancialTools.Summary s) {
        return "Neste mês, sobraram " + money(s.result()) + " (receitas de " + money(s.income())
                + " menos despesas de " + money(s.expense()) + "). "
                + (s.result().signum() >= 0
                ? "Se mantiver esse ritmo, em 6 meses você acumula cerca de " + money(s.result().multiply(BigDecimal.valueOf(6))) + "."
                : "O resultado está negativo. Vale revisar as categorias com maior gasto antes de assumir novos compromissos.");
    }

    private String categoryAnswer(FinancialTools.Summary s) {
        List<FinancialTools.CategoryExpense> categories = tools.getExpensesByCategory(null);
        if (categories.isEmpty()) {
            return "Ainda não há despesas registradas neste mês. Registre suas movimentações para eu analisar onde você gasta mais.";
        }
        StringBuilder sb = new StringBuilder("Em " + s.period() + ", a distribuição das suas despesas é:");
        for (var c : categories) {
            sb.append("\n• ").append(c.category()).append(": ").append(money(c.total()))
                    .append(" (").append(percent(c.percentage())).append(")");
        }
        var top = categories.get(0);
        sb.append("\n\nO maior peso está em ").append(top.category())
                .append(". Reduzir 10% nessa categoria liberaria ").append(money(top.total().multiply(BigDecimal.valueOf(0.1)))).append(" por mês.");
        return sb.toString();
    }

    private String budgetAnswer() {
        List<FinancialTools.BudgetView> budgets = tools.getBudgetStatus(null);
        if (budgets.isEmpty()) {
            return "Você ainda não criou orçamentos para este mês. Definir limites por categoria ajuda a acompanhar o ritmo dos gastos.";
        }
        StringBuilder sb = new StringBuilder("Situação dos orçamentos deste mês:");
        for (var b : budgets) {
            sb.append("\n• ").append(b.category()).append(": ").append(money(b.used())).append(" de ")
                    .append(money(b.limit())).append(" (").append(percent(b.percentage())).append(") — ")
                    .append(switch (b.level()) {
                        case "OVER" -> "limite ultrapassado";
                        case "WARNING" -> "atenção, perto do limite";
                        case "ATTENTION" -> "metade do limite utilizada";
                        default -> "dentro do limite";
                    });
        }
        return sb.toString();
    }

    private String goalsAnswer() {
        List<FinancialTools.GoalView> goals = tools.getFinancialGoals();
        if (goals.isEmpty()) {
            return "Você ainda não possui metas cadastradas. Posso simular quanto guardar por mês para um objetivo específico.";
        }
        StringBuilder sb = new StringBuilder("Suas metas financeiras:");
        for (var g : goals) {
            sb.append("\n• ").append(g.name()).append(": ").append(money(g.saved())).append(" de ")
                    .append(money(g.target())).append(" (").append(percent(g.progressPercentage())).append(")");
            if (g.monthlyRequired() != null && g.monthlyRequired().signum() > 0) {
                sb.append(" — faltam ").append(money(g.remaining())).append(", cerca de ")
                        .append(money(g.monthlyRequired())).append(" por mês");
            }
        }
        return sb.toString();
    }

    private String debtAnswer() {
        FinancialTools.DebtView debt = tools.getDebtSummary();
        if (debt.activeDebts() == 0) {
            return "Não há dívidas ativas registradas. Se você tiver financiamentos ou empréstimos, cadastre-os para acompanhar o saldo devedor.";
        }
        return "Você possui " + debt.activeDebts() + " dívida(s) ativa(s), com saldo devedor total de "
                + money(debt.totalOutstanding()) + " e compromisso mensal de " + money(debt.monthlyCommitment())
                + ". Posso simular a quitação antecipada informando um valor extra por mês.";
    }

    private String recurringAnswer() {
        FinancialTools.RecurringView recurring = tools.getRecurringExpenses();
        if (recurring.activeCount() == 0) {
            return "Não há assinaturas ativas registradas. Cadastre serviços recorrentes para acompanhar o custo mensal e anual.";
        }
        return "Você tem " + recurring.activeCount() + " assinatura(s) ativa(s), custando "
                + money(recurring.monthlyTotal()) + " por mês e " + money(recurring.annualTotal())
                + " por ano. " + String.join("; ", recurring.items()) + ".";
    }

    private String forecastAnswer() {
        FinancialTools.ForecastView forecast = tools.getFinancialForecast(6);
        return "Projeção para os próximos " + forecast.months() + " meses: com receita média de "
                + money(forecast.averageIncome()) + " e despesa média de " + money(forecast.averageExpense())
                + ", o resultado médio é " + money(forecast.averageResult()) + " por mês. O saldo projetado é "
                + money(forecast.projectedBalance()) + ". " + forecast.assumption();
    }

    private String savingsSimulationAnswer(BigDecimal amount) {
        FinancialTools.SavingsView simulation = tools.simulateSavings(amount);
        return "Você quer economizar " + money(amount) + " por mês. Seu resultado médio mensal é "
                + money(simulation.averageMonthlyResult()) + ". "
                + (simulation.feasible() ? "A meta é compatível com o seu histórico. " : "A meta está acima do seu resultado médio atual. ")
                + "Em 6 meses isso representaria " + money(simulation.projectedSixMonths())
                + " e, em 12 meses, " + money(simulation.projectedTwelveMonths()) + ". "
                + simulation.message();
    }

    private String suggestions() {
        return "Você pode me perguntar:\n• Quanto gastei este mês?\n• Onde estou gastando mais?\n"
                + "• Como estão meus orçamentos?\n• Quanto preciso guardar por mês?\n• Qual é a previsão para os próximos meses?";
    }

    private AssistantReply reply(String content, List<String> used, String period) {
        return new AssistantReply(content, used.stream().distinct().toList(), period);
    }

    private boolean contains(String text, String... terms) {
        for (String term : terms) {
            if (text.contains(term)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    static BigDecimal extractAmount(String text) {
        if (text == null) {
            return null;
        }
        var matcher = java.util.regex.Pattern
                .compile("(?:r\\$\\s*)?(\\d{1,3}(?:\\.\\d{3})+|\\d+)(?:[.,](\\d{1,2}))?")
                .matcher(text.toLowerCase(Locale.ROOT));
        if (!matcher.find()) {
            return null;
        }
        String integer = matcher.group(1).replace(".", "");
        String decimals = matcher.group(2) == null ? "00" : (matcher.group(2) + "00").substring(0, 2);
        return new BigDecimal(integer + "." + decimals);
    }

    private String money(BigDecimal value) {
        if (value == null) {
            value = BigDecimal.ZERO;
        }
        return NumberFormat.getCurrencyInstance(PT_BR).format(value);
    }

    private String percent(BigDecimal value) {
        if (value == null) {
            value = BigDecimal.ZERO;
        }
        return value.setScale(1, RoundingMode.HALF_UP).toPlainString().replace('.', ',') + "%";
    }
}

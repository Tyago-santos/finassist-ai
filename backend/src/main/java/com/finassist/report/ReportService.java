package com.finassist.report;

import com.finassist.category.Category;
import com.finassist.category.CategoryRepository;
import com.finassist.shared.domain.FinancialType;
import com.finassist.shared.security.CurrentUser;
import com.finassist.transaction.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;
    private final CurrentUser currentUser;

    public ReportService(TransactionRepository transactionRepository,
                         CategoryRepository categoryRepository,
                         CurrentUser currentUser) {
        this.transactionRepository = transactionRepository;
        this.categoryRepository = categoryRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public MonthlyReportResponse monthly(LocalDate month) {
        UUID userId = currentUser.id();
        LocalDate reference = month == null ? LocalDate.now().withDayOfMonth(1) : month.withDayOfMonth(1);
        LocalDate from = reference;
        LocalDate to = reference.withDayOfMonth(reference.lengthOfMonth());

        BigDecimal income = transactionRepository.sumByUserAndTypeAndPeriod(userId, FinancialType.INCOME, from, to);
        BigDecimal expense = transactionRepository.sumByUserAndTypeAndPeriod(userId, FinancialType.EXPENSE, from, to);
        BigDecimal result = income.subtract(expense);

        LocalDate prev = reference.minusMonths(1);
        BigDecimal previousIncome = transactionRepository.sumByUserAndTypeAndPeriod(userId, FinancialType.INCOME,
                prev, prev.withDayOfMonth(prev.lengthOfMonth()));
        BigDecimal previousExpense = transactionRepository.sumByUserAndTypeAndPeriod(userId, FinancialType.EXPENSE,
                prev, prev.withDayOfMonth(prev.lengthOfMonth()));

        List<TransactionRepository.CategoryTotal> totals =
                transactionRepository.sumByCategory(userId, FinancialType.EXPENSE, from, to);
        Map<UUID, Category> categories = categoryRepository.findAllById(
                        totals.stream().map(TransactionRepository.CategoryTotal::getCategoryId)
                                .filter(java.util.Objects::nonNull).toList())
                .stream().collect(Collectors.toMap(Category::getId, Function.identity()));

        List<CategoryReportRow> rows = totals.stream().map(item -> {
            Category category = item.getCategoryId() == null ? null : categories.get(item.getCategoryId());
            return new CategoryReportRow(
                    item.getCategoryId() == null ? null : item.getCategoryId().toString(),
                    category == null ? "Sem categoria" : category.getName(),
                    category == null ? "#8ba39a" : category.getColor(),
                    category == null ? null : category.getIcon(),
                    item.getTotal(),
                    expense.signum() == 0 ? BigDecimal.ZERO
                            : item.getTotal().multiply(BigDecimal.valueOf(100)).divide(expense, 1, RoundingMode.HALF_UP),
                    item.getCount());
        }).toList();

        long count = transactionRepository.countByUserIdAndDateBetween(userId, from, to);

        return new MonthlyReportResponse(reference,
                reference.format(DateTimeFormatter.ofPattern("MMMM 'de' yyyy", PT_BR)),
                income, expense, result,
                income.signum() == 0 ? BigDecimal.ZERO
                        : result.multiply(BigDecimal.valueOf(100)).divide(income, 1, RoundingMode.HALF_UP),
                count, previousIncome, previousExpense,
                change(income, previousIncome), change(expense, previousExpense), rows);
    }

    @Transactional(readOnly = true)
    public String exportCsv(LocalDate from, LocalDate to) {
        LocalDate start = from == null ? LocalDate.now().withDayOfMonth(1) : from;
        LocalDate end = to == null ? LocalDate.now() : to;
        var transactions = transactionRepository.findByUserIdAndDateBetweenOrderByDateAscCreatedAtAsc(
                currentUser.id(), start, end);
        Map<UUID, Category> categories = categoryRepository.findAllById(
                        transactions.stream().map(t -> t.getCategoryId())
                                .filter(java.util.Objects::nonNull).toList())
                .stream().collect(Collectors.toMap(Category::getId, Function.identity()));
        StringBuilder csv = new StringBuilder("data;descricao;tipo;categoria;valor;status\n");
        for (var t : transactions) {
            Category category = t.getCategoryId() == null ? null : categories.get(t.getCategoryId());
            csv.append(t.getDate()).append(';')
                    .append(escape(t.getDescription())).append(';')
                    .append(t.getType()).append(';')
                    .append(category == null ? "" : escape(category.getName())).append(';')
                    .append(t.getAmount().toPlainString().replace('.', ',')).append(';')
                    .append(t.getStatus()).append('\n');
        }
        return csv.toString();
    }

    private String escape(String value) {
        return value.replace(";", ",").replace("\n", " ");
    }

    private BigDecimal change(BigDecimal current, BigDecimal previous) {
        if (previous.signum() == 0) {
            return current.signum() == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(100);
        }
        return current.subtract(previous).multiply(BigDecimal.valueOf(100))
                .divide(previous, 1, RoundingMode.HALF_UP);
    }
}

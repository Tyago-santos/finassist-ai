package com.finassist.budget;

import com.finassist.category.Category;
import com.finassist.category.CategoryRepository;
import com.finassist.shared.domain.FinancialType;
import com.finassist.shared.exception.ApiException;
import com.finassist.shared.security.CurrentUser;
import com.finassist.transaction.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final TransactionRepository transactionRepository;
    private final CurrentUser currentUser;

    public BudgetService(BudgetRepository budgetRepository,
                         CategoryRepository categoryRepository,
                         TransactionRepository transactionRepository,
                         CurrentUser currentUser) {
        this.budgetRepository = budgetRepository;
        this.categoryRepository = categoryRepository;
        this.transactionRepository = transactionRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<BudgetResponse> list(LocalDate month) {
        LocalDate reference = normalize(month);
        return budgetRepository.findByUserIdAndReferenceMonthOrderByIdAsc(currentUser.id(), reference)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public BudgetResponse create(BudgetRequest request) {
        UUID userId = currentUser.id();
        LocalDate reference = normalize(request.referenceMonth());
        Category category = categoryRepository.findAvailableById(request.categoryId(), userId)
                .orElseThrow(() -> ApiException.badRequest("Categoria não encontrada."));
        if (category.getType() != FinancialType.EXPENSE) {
            throw ApiException.badRequest("Orçamentos são permitidos apenas para categorias de despesa.");
        }
        if (budgetRepository.findByUserIdAndCategoryIdAndReferenceMonth(userId, category.getId(), reference).isPresent()) {
            throw ApiException.conflict("Já existe um orçamento para esta categoria no mês informado.");
        }
        Budget budget = new Budget();
        budget.setUserId(userId);
        budget.setCategoryId(category.getId());
        budget.setReferenceMonth(reference);
        apply(budget, request);
        return toResponse(budgetRepository.save(budget));
    }

    @Transactional
    public BudgetResponse update(UUID id, BudgetRequest request) {
        Budget budget = budgetRepository.findByIdAndUserId(id, currentUser.id())
                .orElseThrow(() -> ApiException.notFound("Orçamento não encontrado."));
        budget.setReferenceMonth(normalize(request.referenceMonth()));
        apply(budget, request);
        return toResponse(budgetRepository.save(budget));
    }

    @Transactional
    public void delete(UUID id) {
        Budget budget = budgetRepository.findByIdAndUserId(id, currentUser.id())
                .orElseThrow(() -> ApiException.notFound("Orçamento não encontrado."));
        budgetRepository.delete(budget);
    }

    private void apply(Budget budget, BudgetRequest request) {
        budget.setLimitAmount(request.limitAmount());
        budget.setAlert50(request.alert50());
        budget.setAlert80(request.alert80());
        budget.setAlert100(request.alert100());
    }

    private BudgetResponse toResponse(Budget budget) {
        Category category = categoryRepository.findById(budget.getCategoryId()).orElse(null);
        LocalDate start = budget.getReferenceMonth();
        LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
        BigDecimal used = transactionRepository.sumExpenseByCategoryAndPeriod(
                budget.getUserId(), budget.getCategoryId(), start, end);
        BigDecimal available = budget.getLimitAmount().subtract(used);
        BigDecimal percentage = budget.getLimitAmount().signum() == 0 ? BigDecimal.ZERO
                : used.multiply(BigDecimal.valueOf(100)).divide(budget.getLimitAmount(), 1, RoundingMode.HALF_UP);

        List<Integer> alerts = new ArrayList<>();
        if (budget.isAlert50() && percentage.compareTo(BigDecimal.valueOf(50)) >= 0) alerts.add(50);
        if (budget.isAlert80() && percentage.compareTo(BigDecimal.valueOf(80)) >= 0) alerts.add(80);
        if (budget.isAlert100() && percentage.compareTo(BigDecimal.valueOf(100)) >= 0) alerts.add(100);

        String level = percentage.compareTo(BigDecimal.valueOf(100)) >= 0 ? "OVER"
                : percentage.compareTo(BigDecimal.valueOf(80)) >= 0 ? "WARNING"
                : percentage.compareTo(BigDecimal.valueOf(50)) >= 0 ? "ATTENTION" : "OK";

        return new BudgetResponse(budget.getId(), budget.getCategoryId(),
                category == null ? "Categoria" : category.getName(),
                category == null ? "#48d890" : category.getColor(),
                category == null ? null : category.getIcon(),
                budget.getReferenceMonth(), budget.getLimitAmount(), used, available,
                percentage, level, alerts, budget.isAlert50(), budget.isAlert80(), budget.isAlert100());
    }

    private LocalDate normalize(LocalDate month) {
        LocalDate value = month == null ? LocalDate.now() : month;
        return value.withDayOfMonth(1);
    }
}

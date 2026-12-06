package com.finassist.planning;

import com.finassist.shared.domain.FinancialType;
import com.finassist.shared.exception.ApiException;
import com.finassist.shared.security.CurrentUser;
import com.finassist.transaction.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class PurchaseService {

    private final PurchasePlanRepository purchasePlanRepository;
    private final TransactionRepository transactionRepository;
    private final CurrentUser currentUser;

    public PurchaseService(PurchasePlanRepository purchasePlanRepository,
                           TransactionRepository transactionRepository,
                           CurrentUser currentUser) {
        this.purchasePlanRepository = purchasePlanRepository;
        this.transactionRepository = transactionRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<PurchaseSimulationResponse> list() {
        return purchasePlanRepository.findByUserIdOrderByCreatedAtDesc(currentUser.id()).stream()
                .map(plan -> simulate(plan.getTotalAmount(), plan.getInstallments(), plan.getTargetDate(),
                        plan.getMonthlyAmount(), plan.getId(), plan.getName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public PurchaseSimulationResponse simulate(PurchaseSimulationRequest request) {
        return simulate(request.amount(), request.installments(), request.targetDate(),
                request.monthlySaving(), null, request.name());
    }

    @Transactional
    public PurchaseSimulationResponse save(PurchaseSimulationRequest request) {
        PurchasePlan plan = new PurchasePlan();
        plan.setUserId(currentUser.id());
        plan.setName(request.name().trim());
        plan.setTotalAmount(request.amount());
        plan.setInstallments(request.installments());
        plan.setTargetDate(request.targetDate());
        plan.setPaymentMethod(request.paymentMethod() == null ? "CASH" : request.paymentMethod());
        plan.setMonthlyAmount(request.monthlySaving());
        plan = purchasePlanRepository.save(plan);
        return simulate(request.amount(), request.installments(), request.targetDate(),
                request.monthlySaving(), plan.getId(), plan.getName());
    }

    @Transactional
    public void delete(UUID id) {
        PurchasePlan plan = purchasePlanRepository.findByIdAndUserId(id, currentUser.id())
                .orElseThrow(() -> ApiException.notFound("Planejamento não encontrado."));
        purchasePlanRepository.delete(plan);
    }

    private PurchaseSimulationResponse simulate(BigDecimal amount, int installments, LocalDate targetDate,
                                                BigDecimal monthlySaving, UUID planId, String name) {
        UUID userId = currentUser.id();
        int safeInstallments = Math.max(1, installments);
        BigDecimal installment = amount.divide(BigDecimal.valueOf(safeInstallments), 2, RoundingMode.HALF_UP);
        LocalDate reference = LocalDate.now().withDayOfMonth(1);
        BigDecimal income = transactionRepository.sumByUserAndTypeAndPeriod(userId, FinancialType.INCOME,
                reference, reference.withDayOfMonth(reference.lengthOfMonth()));
        BigDecimal impact = income.signum() == 0 ? BigDecimal.ZERO
                : installment.multiply(BigDecimal.valueOf(100)).divide(income, 1, RoundingMode.HALF_UP);

        BigDecimal savings = monthlySaving;
        if (savings == null || savings.signum() <= 0) {
            savings = averageMonthlyResult(userId);
        }
        int monthsToSave = savings.signum() <= 0 ? Integer.MAX_VALUE
                : amount.divide(savings, 0, RoundingMode.CEILING).intValue();
        boolean feasible = targetDate == null || monthsToSave == Integer.MAX_VALUE
                || ChronoUnit.MONTHS.between(YearMonth.from(LocalDate.now()), YearMonth.from(targetDate)) >= monthsToSave;

        String message;
        if (monthsToSave == Integer.MAX_VALUE) {
            message = "Com o resultado médio atual não é possível estimar uma data. Informe quanto pretende guardar por mês.";
        } else if (targetDate != null && !feasible) {
            message = "No ritmo atual seriam necessários " + monthsToSave
                    + " meses para economizar. Considere ajustar a data ou o valor mensal.";
        } else {
            message = "Guardando " + savings.setScale(2, RoundingMode.HALF_UP)
                    + " por mês, você alcança o valor em " + monthsToSave + " meses.";
        }
        if (impact.compareTo(BigDecimal.valueOf(30)) > 0) {
            message += " O parcelamento comprometeria " + impact + "% da sua renda mensal.";
        }
        return new PurchaseSimulationResponse(planId, name, amount, safeInstallments, installment, income,
                impact, monthsToSave == Integer.MAX_VALUE ? -1 : monthsToSave, targetDate, feasible, message);
    }

    private BigDecimal averageMonthlyResult(UUID userId) {
        LocalDate reference = LocalDate.now().withDayOfMonth(1);
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < 3; i++) {
            LocalDate start = reference.minusMonths(i);
            LocalDate end = start.withDayOfMonth(start.lengthOfMonth());
            total = total.add(transactionRepository.sumByUserAndTypeAndPeriod(userId, FinancialType.INCOME, start, end))
                    .subtract(transactionRepository.sumByUserAndTypeAndPeriod(userId, FinancialType.EXPENSE, start, end));
        }
        return total.divide(BigDecimal.valueOf(3), 2, RoundingMode.HALF_UP).max(BigDecimal.ZERO);
    }
}

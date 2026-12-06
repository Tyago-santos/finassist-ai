package com.finassist.debt;

import com.finassist.shared.exception.ApiException;
import com.finassist.shared.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class DebtService {

    private final DebtRepository debtRepository;
    private final DebtPaymentRepository paymentRepository;
    private final CurrentUser currentUser;

    public DebtService(DebtRepository debtRepository,
                       DebtPaymentRepository paymentRepository,
                       CurrentUser currentUser) {
        this.debtRepository = debtRepository;
        this.paymentRepository = paymentRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<DebtResponse> list() {
        return debtRepository.findByUserIdOrderByStatusAscDueDateAsc(currentUser.id())
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DebtSummaryResponse summary() {
        List<Debt> debts = debtRepository.findByUserIdOrderByStatusAscDueDateAsc(currentUser.id());
        List<Debt> active = debts.stream().filter(d -> d.getStatus() == DebtStatus.ACTIVE).toList();
        BigDecimal original = debts.stream().map(Debt::getOriginalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = active.stream().map(Debt::getOutstandingAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal paid = original.subtract(outstanding).max(BigDecimal.ZERO);
        BigDecimal monthly = active.stream()
                .map(d -> d.getInstallmentAmount() == null ? BigDecimal.ZERO : d.getInstallmentAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new DebtSummaryResponse(original, outstanding, paid, monthly, active.size(),
                debts.stream().map(this::toResponse).toList());
    }

    @Transactional
    public DebtResponse create(DebtRequest request) {
        Debt debt = new Debt();
        debt.setUserId(currentUser.id());
        apply(debt, request);
        return toResponse(debtRepository.save(debt));
    }

    @Transactional
    public DebtResponse update(UUID id, DebtRequest request) {
        Debt debt = find(id);
        apply(debt, request);
        return toResponse(debtRepository.save(debt));
    }

    @Transactional
    public DebtResponse registerPayment(UUID id, DebtPaymentRequest request) {
        Debt debt = find(id);
        if (debt.getStatus() == DebtStatus.PAID) {
            throw ApiException.badRequest("Esta dívida já está quitada.");
        }
        if (request.amount().compareTo(debt.getOutstandingAmount()) > 0) {
            throw ApiException.badRequest("O pagamento não pode superar o saldo devedor.");
        }
        DebtPayment payment = new DebtPayment();
        payment.setDebtId(debt.getId());
        payment.setAmount(request.amount());
        payment.setPaidAt(request.paidAt() == null ? LocalDate.now() : request.paidAt());
        payment.setNote(request.note());
        paymentRepository.save(payment);

        debt.setOutstandingAmount(debt.getOutstandingAmount().subtract(request.amount()));
        if (debt.getOutstandingAmount().signum() == 0) {
            debt.setStatus(DebtStatus.PAID);
        }
        return toResponse(debtRepository.save(debt));
    }

    @Transactional(readOnly = true)
    public SimulationResponse simulate(UUID id, SimulationRequest request) {
        Debt debt = find(id);
        BigDecimal extra = request.extraMonthly() == null ? BigDecimal.ZERO : request.extraMonthly();
        BigDecimal basePayment = debt.getInstallmentAmount() == null
                ? debt.getOutstandingAmount() : debt.getInstallmentAmount();
        BigDecimal monthlyPayment = basePayment.add(extra);
        BigDecimal balance = debt.getOutstandingAmount();
        BigDecimal rate = debt.getInterestRate() == null ? BigDecimal.ZERO
                : debt.getInterestRate().divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP);
        BigDecimal totalInterest = BigDecimal.ZERO;
        int months = 0;

        while (balance.signum() > 0 && months < 600) {
            BigDecimal interest = balance.multiply(rate).setScale(2, RoundingMode.HALF_UP);
            balance = balance.add(interest);
            totalInterest = totalInterest.add(interest);
            BigDecimal payment = monthlyPayment.min(balance);
            if (payment.compareTo(interest) <= 0 && rate.signum() > 0) {
                return new SimulationResponse(false, 0, BigDecimal.ZERO, BigDecimal.ZERO, monthlyPayment,
                        "O pagamento mensal não cobre os juros. Aumente o valor pago por mês.");
            }
            balance = balance.subtract(payment);
            months++;
        }
        return new SimulationResponse(true, months, debt.getOutstandingAmount().add(totalInterest),
                totalInterest, monthlyPayment,
                "Simulação estimada com juros compostos mensais. Valores podem variar conforme o contrato.");
    }

    @Transactional
    public void delete(UUID id) {
        debtRepository.delete(find(id));
    }

    private void apply(Debt debt, DebtRequest request) {
        debt.setName(request.name().trim());
        debt.setCreditor(request.creditor());
        debt.setOriginalAmount(request.originalAmount());
        debt.setOutstandingAmount(request.outstandingAmount());
        debt.setInterestRate(request.interestRate() == null ? BigDecimal.ZERO : request.interestRate());
        debt.setInstallments(request.installments());
        debt.setInstallmentAmount(request.installmentAmount());
        debt.setDueDate(request.dueDate());
        debt.setStatus(request.outstandingAmount().signum() == 0 ? DebtStatus.PAID
                : (request.status() == null ? DebtStatus.ACTIVE : request.status()));
    }

    private Debt find(UUID id) {
        return debtRepository.findByIdAndUserId(id, currentUser.id())
                .orElseThrow(() -> ApiException.notFound("Dívida não encontrada."));
    }

    private DebtResponse toResponse(Debt debt) {
        return new DebtResponse(debt.getId(), debt.getName(), debt.getCreditor(), debt.getOriginalAmount(),
                debt.getOutstandingAmount(), debt.getOriginalAmount().subtract(debt.getOutstandingAmount()),
                debt.getInterestRate(), debt.getInstallments(), debt.getInstallmentAmount(), debt.getDueDate(),
                debt.getStatus(), paymentRepository.findByDebtIdOrderByPaidAtDesc(debt.getId()).stream()
                .map(p -> new DebtPaymentResponse(p.getId(), p.getAmount(), p.getPaidAt(), p.getNote())).toList());
    }
}

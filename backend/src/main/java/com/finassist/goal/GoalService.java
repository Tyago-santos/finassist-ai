package com.finassist.goal;

import com.finassist.shared.exception.ApiException;
import com.finassist.shared.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Service
public class GoalService {

    private final GoalRepository goalRepository;
    private final CurrentUser currentUser;

    public GoalService(GoalRepository goalRepository, CurrentUser currentUser) {
        this.goalRepository = goalRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<GoalResponse> list() {
        return goalRepository.findByUserIdOrderByCreatedAtDesc(currentUser.id())
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public GoalResponse create(GoalRequest request) {
        FinancialGoal goal = new FinancialGoal();
        goal.setUserId(currentUser.id());
        apply(goal, request);
        return toResponse(goalRepository.save(goal));
    }

    @Transactional
    public GoalResponse update(UUID id, GoalRequest request) {
        FinancialGoal goal = find(id);
        apply(goal, request);
        return toResponse(goalRepository.save(goal));
    }

    @Transactional
    public GoalResponse contribute(UUID id, ContributionRequest request) {
        FinancialGoal goal = find(id);
        if (goal.getStatus() != GoalStatus.ACTIVE) {
            throw ApiException.badRequest("Apenas metas ativas podem receber contribuições.");
        }
        goal.setSavedAmount(goal.getSavedAmount().add(request.amount()));
        if (goal.getSavedAmount().compareTo(goal.getTargetAmount()) >= 0) {
            goal.setSavedAmount(goal.getTargetAmount());
            goal.setStatus(GoalStatus.COMPLETED);
        }
        return toResponse(goalRepository.save(goal));
    }

    @Transactional
    public void delete(UUID id) {
        goalRepository.delete(find(id));
    }

    private void apply(FinancialGoal goal, GoalRequest request) {
        goal.setName(request.name().trim());
        goal.setDescription(request.description());
        goal.setTargetAmount(request.targetAmount());
        goal.setSavedAmount(request.savedAmount() == null ? BigDecimal.ZERO : request.savedAmount());
        goal.setDeadline(request.deadline());
        goal.setStatus(request.status() == null ? GoalStatus.ACTIVE : request.status());
        if (goal.getSavedAmount().compareTo(goal.getTargetAmount()) >= 0) {
            goal.setStatus(GoalStatus.COMPLETED);
        }
    }

    private FinancialGoal find(UUID id) {
        return goalRepository.findByIdAndUserId(id, currentUser.id())
                .orElseThrow(() -> ApiException.notFound("Meta não encontrada."));
    }

    private GoalResponse toResponse(FinancialGoal goal) {
        BigDecimal remaining = goal.getTargetAmount().subtract(goal.getSavedAmount()).max(BigDecimal.ZERO);
        BigDecimal progress = goal.getSavedAmount().multiply(BigDecimal.valueOf(100))
                .divide(goal.getTargetAmount(), 1, RoundingMode.HALF_UP);
        BigDecimal monthly = BigDecimal.ZERO;
        if (goal.getDeadline() != null && remaining.signum() > 0) {
            long months = Math.max(1, ChronoUnit.MONTHS.between(LocalDate.now().withDayOfMonth(1),
                    goal.getDeadline().withDayOfMonth(1)));
            monthly = remaining.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        }
        return new GoalResponse(goal.getId(), goal.getName(), goal.getDescription(), goal.getTargetAmount(),
                goal.getSavedAmount(), remaining, progress.min(BigDecimal.valueOf(100)), monthly,
                goal.getDeadline(), goal.getStatus());
    }
}

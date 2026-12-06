package com.finassist.goal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GoalRepository extends JpaRepository<FinancialGoal, UUID> {

    List<FinancialGoal> findByUserIdOrderByCreatedAtDesc(UUID userId);

    List<FinancialGoal> findByUserIdAndStatusOrderByDeadlineAsc(UUID userId, GoalStatus status);

    Optional<FinancialGoal> findByIdAndUserId(UUID id, UUID userId);

    long countByUserId(UUID userId);

    long countByUserIdAndStatus(UUID userId, GoalStatus status);
}

package com.finassist.budget;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BudgetRepository extends JpaRepository<Budget, UUID> {

    List<Budget> findByUserIdAndReferenceMonthOrderByIdAsc(UUID userId, LocalDate referenceMonth);

    Optional<Budget> findByIdAndUserId(UUID id, UUID userId);

    Optional<Budget> findByUserIdAndCategoryIdAndReferenceMonth(UUID userId, UUID categoryId, LocalDate month);

    long countByUserId(UUID userId);
}

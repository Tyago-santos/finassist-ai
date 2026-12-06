package com.finassist.debt;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DebtRepository extends JpaRepository<Debt, UUID> {

    List<Debt> findByUserIdOrderByStatusAscDueDateAsc(UUID userId);

    Optional<Debt> findByIdAndUserId(UUID id, UUID userId);

    List<Debt> findByUserIdAndStatus(UUID userId, DebtStatus status);
}

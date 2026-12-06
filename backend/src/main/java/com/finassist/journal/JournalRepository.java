package com.finassist.journal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JournalRepository extends JpaRepository<FinancialJournal, UUID> {
    List<FinancialJournal> findByUserIdOrderByCreatedAtDesc(UUID userId);
    Optional<FinancialJournal> findByIdAndUserId(UUID id, UUID userId);
}

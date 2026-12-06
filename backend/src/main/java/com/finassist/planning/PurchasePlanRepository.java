package com.finassist.planning;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PurchasePlanRepository extends JpaRepository<PurchasePlan, UUID> {
    List<PurchasePlan> findByUserIdOrderByCreatedAtDesc(UUID userId);
    Optional<PurchasePlan> findByIdAndUserId(UUID id, UUID userId);
}

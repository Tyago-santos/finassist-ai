package com.finassist.asset;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AssetRepository extends JpaRepository<Asset, UUID> {
    List<Asset> findByUserIdOrderByValueDesc(UUID userId);
    Optional<Asset> findByIdAndUserId(UUID id, UUID userId);
}

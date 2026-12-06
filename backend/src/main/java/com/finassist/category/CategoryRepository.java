package com.finassist.category;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    @Query("""
            select c from Category c
            where (c.userId = :userId or c.userId is null) and c.archived = false
            order by c.type, c.name
            """)
    List<Category> findAvailable(@Param("userId") UUID userId);

    @Query("""
            select c from Category c
            where c.id = :id and (c.userId = :userId or c.userId is null)
            """)
    Optional<Category> findAvailableById(@Param("id") UUID id, @Param("userId") UUID userId);

    @Query("""
            select c from Category c
            where (c.userId = :userId or c.userId is null)
            order by c.type, c.name
            """)
    List<Category> findAllVisible(@Param("userId") UUID userId);

    boolean existsByUserIdAndNameIgnoreCaseAndTypeAndArchivedFalse(UUID userId, String name,
                                                                  com.finassist.shared.domain.FinancialType type);
}

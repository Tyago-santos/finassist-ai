package com.finassist.transaction;

import com.finassist.shared.domain.FinancialType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID>,
        JpaSpecificationExecutor<Transaction> {

    @Query("""
            select coalesce(sum(t.amount), 0) from Transaction t
            where t.accountId = :accountId and t.userId = :userId
              and t.type = :type and t.status = com.finassist.transaction.TransactionStatus.CONFIRMED
            """)
    BigDecimal sumByAccountAndType(@Param("accountId") UUID accountId,
                                   @Param("userId") UUID userId,
                                   @Param("type") FinancialType type);

    @Query("""
            select coalesce(sum(t.amount), 0) from Transaction t
            where t.userId = :userId and t.type = :type
              and t.status = com.finassist.transaction.TransactionStatus.CONFIRMED
            """)
    BigDecimal sumByUserAndType(@Param("userId") UUID userId, @Param("type") FinancialType type);

    @Query("""
            select coalesce(sum(t.amount), 0) from Transaction t
            where t.userId = :userId and t.type = :type
              and t.status = com.finassist.transaction.TransactionStatus.CONFIRMED
              and t.date <= :until
            """)
    BigDecimal sumByUserAndTypeUntil(@Param("userId") UUID userId,
                                     @Param("type") FinancialType type,
                                     @Param("until") LocalDate until);

    @Query("""
            select coalesce(sum(t.amount), 0) from Transaction t
            where t.userId = :userId and t.type = :type
              and t.status = com.finassist.transaction.TransactionStatus.CONFIRMED
              and t.date between :from and :to
            """)
    BigDecimal sumByUserAndTypeAndPeriod(@Param("userId") UUID userId,
                                         @Param("type") FinancialType type,
                                         @Param("from") LocalDate from,
                                         @Param("to") LocalDate to);

    @Query("""
            select coalesce(sum(t.amount), 0) from Transaction t
            where t.userId = :userId and t.categoryId = :categoryId
              and t.type = com.finassist.shared.domain.FinancialType.EXPENSE
              and t.status = com.finassist.transaction.TransactionStatus.CONFIRMED
              and t.date between :from and :to
            """)
    BigDecimal sumExpenseByCategoryAndPeriod(@Param("userId") UUID userId,
                                             @Param("categoryId") UUID categoryId,
                                             @Param("from") LocalDate from,
                                             @Param("to") LocalDate to);

    @Query("""
            select t.categoryId as categoryId, sum(t.amount) as total, count(t) as count
            from Transaction t
            where t.userId = :userId and t.type = :type
              and t.status = com.finassist.transaction.TransactionStatus.CONFIRMED
              and t.date between :from and :to
            group by t.categoryId
            order by sum(t.amount) desc
            """)
    List<CategoryTotal> sumByCategory(@Param("userId") UUID userId,
                                      @Param("type") FinancialType type,
                                      @Param("from") LocalDate from,
                                      @Param("to") LocalDate to);

    List<Transaction> findByUserIdAndDateBetweenOrderByDateAscCreatedAtAsc(
            UUID userId, LocalDate from, LocalDate to);

    List<Transaction> findByUserIdOrderByDateDescCreatedAtDesc(UUID userId, Pageable pageable);

    @Query("select t.date from Transaction t where t.userId = :userId")
    List<LocalDate> findDatesByUserId(@Param("userId") UUID userId);

    long countByUserId(UUID userId);

    long countByUserIdAndDateBetween(UUID userId, LocalDate from, LocalDate to);

    @Query("""
            select t.description as description, t.amount as amount, count(t) as count
            from Transaction t
            where t.userId = :userId and t.type = com.finassist.shared.domain.FinancialType.EXPENSE
              and t.date between :from and :to
            group by t.description, t.amount
            having count(t) > 1
            """)
    List<RecurringItem> findPossibleDuplicates(@Param("userId") UUID userId,
                                               @Param("from") LocalDate from,
                                               @Param("to") LocalDate to);

    interface CategoryTotal {
        UUID getCategoryId();

        BigDecimal getTotal();

        long getCount();
    }

    interface RecurringItem {
        String getDescription();

        BigDecimal getAmount();

        long getCount();
    }
}

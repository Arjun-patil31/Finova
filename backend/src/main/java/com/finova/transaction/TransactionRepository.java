package com.finova.transaction;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, UUID>, JpaSpecificationExecutor<Transaction> {

    Optional<Transaction> findByInitiatedByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey);

    @Query("""
            SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t
            WHERE t.sourceAccount.id = :accountId
              AND t.status = com.finova.transaction.TransactionStatus.SUCCESS
              AND t.transactionType IN (
                  com.finova.transaction.TransactionType.TRANSFER,
                  com.finova.transaction.TransactionType.WITHDRAWAL
              )
              AND t.createdAt >= :since
            """)
    BigDecimal sumDailyOutgoingByAccount(@Param("accountId") UUID accountId, @Param("since") Instant since);

    @Query("""
            SELECT t FROM Transaction t
            LEFT JOIN FETCH t.sourceAccount sa
            LEFT JOIN FETCH t.destinationAccount da
            WHERE (sa IS NOT NULL AND sa.user.id = :userId)
               OR (da IS NOT NULL AND da.user.id = :userId)
            ORDER BY t.createdAt DESC
            """)
    List<Transaction> findAllForUser(@Param("userId") UUID userId);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.status = com.finova.transaction.TransactionStatus.SUCCESS")
    BigDecimal sumCompletedVolume();

    @Query("""
            SELECT COUNT(t) FROM Transaction t
            WHERE t.initiatedByUserId = :userId
              AND t.status = com.finova.transaction.TransactionStatus.SUCCESS
              AND t.transactionType IN (
                  com.finova.transaction.TransactionType.TRANSFER,
                  com.finova.transaction.TransactionType.WITHDRAWAL
              )
              AND t.createdAt >= :since
            """)
    long countRecentOutgoingByUser(@Param("userId") UUID userId, @Param("since") Instant since);

    @Query("""
            SELECT COUNT(t) FROM Transaction t
            WHERE t.initiatedByUserId = :userId
              AND t.status = com.finova.transaction.TransactionStatus.FAILED
              AND t.createdAt >= :since
            """)
    long countRecentFailedByUser(@Param("userId") UUID userId, @Param("since") Instant since);
}

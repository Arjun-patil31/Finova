package com.finova.ledger;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, UUID> {

    @Query("""
            SELECT l FROM LedgerEntry l
            JOIN FETCH l.ledgerAccount la
            LEFT JOIN FETCH la.bankAccount ba
            WHERE l.transactionId = :transactionId
            ORDER BY l.entryType ASC
            """)
    List<LedgerEntry> findByTransactionIdWithAccount(@Param("transactionId") UUID transactionId);

    @Query("""
            SELECT l FROM LedgerEntry l
            JOIN FETCH l.ledgerAccount la
            LEFT JOIN FETCH la.bankAccount ba
            WHERE la.bankAccount.id = :bankAccountId
            ORDER BY l.createdAt DESC
            """)
    Page<LedgerEntry> findByBankAccountIdOrderByCreatedAtDesc(
            @Param("bankAccountId") UUID bankAccountId,
            Pageable pageable
    );
}

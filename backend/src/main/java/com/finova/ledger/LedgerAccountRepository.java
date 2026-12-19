package com.finova.ledger;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LedgerAccountRepository extends JpaRepository<LedgerAccount, UUID> {

    Optional<LedgerAccount> findByBankAccountId(UUID bankAccountId);

    Optional<LedgerAccount> findByLedgerCode(String ledgerCode);

    @Query("SELECT la.id FROM LedgerAccount la WHERE la.bankAccount.id = :bankAccountId")
    Optional<UUID> findIdByBankAccountId(@Param("bankAccountId") UUID bankAccountId);

    @Query("SELECT la.id FROM LedgerAccount la WHERE la.ledgerCode = :ledgerCode")
    Optional<UUID> findIdByLedgerCode(@Param("ledgerCode") String ledgerCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT la FROM LedgerAccount la WHERE la.id = :id")
    Optional<LedgerAccount> findByIdForUpdate(@Param("id") UUID id);
}

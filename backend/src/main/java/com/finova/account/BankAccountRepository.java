package com.finova.account;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BankAccountRepository extends JpaRepository<BankAccount, UUID> {

    List<BankAccount> findByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<BankAccount> findByIdAndUserId(UUID id, UUID userId);

    Optional<BankAccount> findByAccountNumber(String accountNumber);

    @Query("SELECT a.id FROM BankAccount a WHERE a.id = :id AND a.user.id = :userId")
    Optional<UUID> findAccountIdByIdAndUserId(@Param("id") UUID id, @Param("userId") UUID userId);

    @Query("SELECT a.id FROM BankAccount a WHERE a.accountNumber = :accountNumber")
    Optional<UUID> findAccountIdByAccountNumber(@Param("accountNumber") String accountNumber);

    boolean existsByAccountNumber(String accountNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM BankAccount a WHERE a.id = :id")
    Optional<BankAccount> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT a FROM BankAccount a
            JOIN FETCH a.user u
            WHERE (:status IS NULL OR a.status = :status)
              AND (LOWER(a.accountNumber) LIKE :pattern
                   OR LOWER(u.firstName) LIKE :pattern
                   OR LOWER(u.lastName) LIKE :pattern
                   OR LOWER(u.email) LIKE :pattern)
            """)
    Page<BankAccount> searchCustomerAccounts(
            @Param("status") AccountStatus status,
            @Param("pattern") String pattern,
            Pageable pageable
    );

    long countByStatus(AccountStatus status);

    @Query("SELECT COALESCE(SUM(a.balance), 0) FROM BankAccount a")
    BigDecimal sumCustomerBalances();
}

package com.finova.loan;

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

public interface LoanRepository extends JpaRepository<Loan, UUID> {

    boolean existsByApplicationId(UUID applicationId);

    boolean existsByUserIdAndStatus(UUID userId, LoanStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM Loan l WHERE l.id = :id")
    Optional<Loan> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT l FROM Loan l
            JOIN FETCH l.user u
            JOIN FETCH l.loanType lt
            JOIN FETCH l.disbursementAccount da
            JOIN FETCH l.repaymentAccount ra
            JOIN FETCH l.application app
            WHERE l.id = :id
            """)
    Optional<Loan> findByIdWithDetails(@Param("id") UUID id);

    @Query("""
            SELECT l FROM Loan l
            JOIN FETCH l.user u
            JOIN FETCH l.loanType lt
            JOIN FETCH l.disbursementAccount da
            JOIN FETCH l.repaymentAccount ra
            JOIN FETCH l.application app
            WHERE l.user.id = :userId
            ORDER BY l.createdAt DESC
            """)
    List<Loan> findByUserIdWithDetails(@Param("userId") UUID userId);

    @Query(
            value = """
                    SELECT l FROM Loan l
                    JOIN FETCH l.user u
                    JOIN FETCH l.loanType lt
                    JOIN FETCH l.repaymentAccount ra
                    WHERE (:status IS NULL OR l.status = :status)
                    ORDER BY l.createdAt DESC
                    """,
            countQuery = "SELECT COUNT(l) FROM Loan l WHERE (:status IS NULL OR l.status = :status)"
    )
    Page<Loan> findByOptionalStatus(@Param("status") LoanStatus status, Pageable pageable);

    @Query("""
            SELECT l FROM Loan l
            JOIN FETCH l.repaymentAccount ra
            JOIN FETCH l.user u
            WHERE l.status = com.finova.loan.LoanStatus.ACTIVE
              AND l.autoDebitEnabled = true
            """)
    List<Loan> findActiveAutoDebitLoans();

    long countByStatus(LoanStatus status);

    @Query("SELECT COALESCE(SUM(l.principalAmount), 0) FROM Loan l")
    BigDecimal sumTotalDisbursedPrincipal();

    @Query("SELECT COALESCE(SUM(l.outstandingPrincipal), 0) FROM Loan l WHERE l.status = com.finova.loan.LoanStatus.ACTIVE")
    BigDecimal sumActiveOutstandingPrincipal();

    @Query("SELECT COALESCE(SUM(l.outstandingPrincipal), 0) FROM Loan l WHERE l.user.id = :userId AND l.status = com.finova.loan.LoanStatus.ACTIVE")
    BigDecimal sumActiveOutstandingByUser(@Param("userId") UUID userId);
}

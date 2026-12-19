package com.finova.emi;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoanPaymentRepository extends JpaRepository<LoanPayment, UUID> {

    @Query("""
            SELECT p FROM LoanPayment p
            JOIN FETCH p.loan l
            JOIN FETCH p.bankAccount ba
            JOIN FETCH p.transaction tx
            LEFT JOIN FETCH p.emiSchedule es
            WHERE p.loan.id = :loanId
            ORDER BY p.paidAt DESC
            """)
    List<LoanPayment> findByLoanIdWithDetails(@Param("loanId") UUID loanId);

    @Query("""
            SELECT p FROM LoanPayment p
            JOIN FETCH p.loan l
            JOIN FETCH p.bankAccount ba
            JOIN FETCH p.transaction tx
            LEFT JOIN FETCH p.emiSchedule es
            WHERE p.user.id = :userId
            ORDER BY p.paidAt DESC
            """)
    List<LoanPayment> findByUserIdWithDetails(@Param("userId") UUID userId);

    Optional<LoanPayment> findByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey);
}

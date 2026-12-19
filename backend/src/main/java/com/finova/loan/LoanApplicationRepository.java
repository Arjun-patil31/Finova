package com.finova.loan;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoanApplicationRepository
        extends JpaRepository<LoanApplication, UUID>, JpaSpecificationExecutor<LoanApplication> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT la FROM LoanApplication la WHERE la.id = :id")
    Optional<LoanApplication> findByIdForUpdate(@Param("id") UUID id);

    @Query("""
            SELECT la FROM LoanApplication la
            JOIN FETCH la.user u
            JOIN FETCH la.loanType lt
            LEFT JOIN FETCH la.disbursementAccount da
            WHERE la.user.id = :userId
            ORDER BY la.createdAt DESC
            """)
    List<LoanApplication> findByUserIdWithDetails(@Param("userId") UUID userId);

    @Query("""
            SELECT la FROM LoanApplication la
            JOIN FETCH la.user u
            JOIN FETCH la.loanType lt
            LEFT JOIN FETCH la.disbursementAccount da
            WHERE la.id = :id
            """)
    Optional<LoanApplication> findByIdWithDetails(@Param("id") UUID id);

    @Query(
            value = """
                    SELECT la FROM LoanApplication la
                    JOIN FETCH la.user u
                    JOIN FETCH la.loanType lt
                    WHERE (:status IS NULL OR la.status = :status)
                    ORDER BY la.createdAt DESC
                    """,
            countQuery = "SELECT COUNT(la) FROM LoanApplication la WHERE (:status IS NULL OR la.status = :status)"
    )
    Page<LoanApplication> findByOptionalStatus(@Param("status") LoanApplicationStatus status, Pageable pageable);

    long countByStatus(LoanApplicationStatus status);
}

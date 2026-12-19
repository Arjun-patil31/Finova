package com.finova.emi;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EmiScheduleRepository extends JpaRepository<EmiSchedule, UUID> {

    List<EmiSchedule> findByLoanIdOrderByInstallmentNumberAsc(UUID loanId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM EmiSchedule e WHERE e.id = :id")
    Optional<EmiSchedule> findByIdForUpdate(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT e FROM EmiSchedule e
            WHERE e.loan.id = :loanId
              AND e.status <> com.finova.emi.EmiStatus.PAID
            ORDER BY e.installmentNumber ASC
            """)
    List<EmiSchedule> findUnpaidByLoanIdForUpdate(@Param("loanId") UUID loanId);

    @Query("""
            SELECT e FROM EmiSchedule e
            WHERE e.loan.id = :loanId
              AND e.status <> com.finova.emi.EmiStatus.PAID
            ORDER BY e.installmentNumber ASC
            """)
    List<EmiSchedule> findUnpaidByLoanId(@Param("loanId") UUID loanId);

    @Query("""
            SELECT e FROM EmiSchedule e
            JOIN FETCH e.loan l
            JOIN FETCH l.user u
            WHERE e.status = com.finova.emi.EmiStatus.UPCOMING
              AND e.dueDate <= :windowEnd
              AND e.dueDate >= :today
            """)
    List<EmiSchedule> findUpcomingEnteringDueWindow(@Param("today") LocalDate today, @Param("windowEnd") LocalDate windowEnd);

    @Query("""
            SELECT e FROM EmiSchedule e
            JOIN FETCH e.loan l
            JOIN FETCH l.user u
            WHERE e.status IN (com.finova.emi.EmiStatus.UPCOMING, com.finova.emi.EmiStatus.DUE)
              AND e.dueDate < :today
            """)
    List<EmiSchedule> findPastDueInstallments(@Param("today") LocalDate today);

    @Query("""
            SELECT e FROM EmiSchedule e
            JOIN FETCH e.loan l
            JOIN FETCH l.user u
            JOIN FETCH l.repaymentAccount ra
            WHERE e.status = com.finova.emi.EmiStatus.OVERDUE
            ORDER BY e.dueDate ASC
            """)
    List<EmiSchedule> findAllOverdueWithDetails();

    @Query("""
            SELECT e FROM EmiSchedule e
            JOIN FETCH e.loan l
            WHERE l.user.id = :userId
              AND e.status IN (com.finova.emi.EmiStatus.DUE, com.finova.emi.EmiStatus.OVERDUE, com.finova.emi.EmiStatus.UPCOMING)
            ORDER BY e.dueDate ASC
            """)
    List<EmiSchedule> findNextUnpaidForUser(@Param("userId") UUID userId);

    long countByStatus(EmiStatus status);

    @Query("""
            SELECT COUNT(e) FROM EmiSchedule e
            WHERE e.loan.user.id = :userId
              AND e.status = com.finova.emi.EmiStatus.OVERDUE
            """)
    long countOverdueByUser(@Param("userId") UUID userId);
}

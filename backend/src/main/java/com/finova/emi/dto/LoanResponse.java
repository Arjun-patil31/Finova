package com.finova.emi.dto;

import com.finova.loan.Loan;
import com.finova.loan.LoanStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record LoanResponse(
        UUID id,
        String loanNumber,
        UUID applicationId,
        String applicationNumber,
        UUID userId,
        String borrowerName,
        String loanName,
        String category,
        UUID disbursementAccountId,
        String disbursementAccountNumber,
        UUID repaymentAccountId,
        String repaymentAccountNumber,
        BigDecimal principalAmount,
        BigDecimal annualInterestRate,
        int tenureMonths,
        BigDecimal monthlyEmi,
        BigDecimal totalInterestPayable,
        BigDecimal totalPayable,
        BigDecimal outstandingPrincipal,
        BigDecimal totalPrincipalPaid,
        BigDecimal totalInterestPaid,
        BigDecimal totalPenaltyPaid,
        LoanStatus status,
        boolean autoDebitEnabled,
        Instant autoDebitConsentAt,
        Instant disbursedAt,
        Instant closedAt,
        String closureType,
        LocalDate nextDueDate
) {
    public static LoanResponse from(Loan loan) {
        return new LoanResponse(
                loan.getId(),
                loan.getLoanNumber(),
                loan.getApplication().getId(),
                loan.getApplication().getApplicationNumber(),
                loan.getUser().getId(),
                loan.getUser().getFullName(),
                loan.getLoanName(),
                loan.getLoanType().getCategory().name(),
                loan.getDisbursementAccount().getId(),
                loan.getDisbursementAccount().getAccountNumber(),
                loan.getRepaymentAccount().getId(),
                loan.getRepaymentAccount().getAccountNumber(),
                loan.getPrincipalAmount(),
                loan.getAnnualInterestRate(),
                loan.getTenureMonths(),
                loan.getMonthlyEmi(),
                loan.getTotalInterestPayable(),
                loan.getTotalPayable(),
                loan.getOutstandingPrincipal(),
                loan.getTotalPrincipalPaid(),
                loan.getTotalInterestPaid(),
                loan.getTotalPenaltyPaid(),
                loan.getStatus(),
                loan.isAutoDebitEnabled(),
                loan.getAutoDebitConsentAt(),
                loan.getDisbursedAt(),
                loan.getClosedAt(),
                loan.getClosureType(),
                loan.getNextDueDate()
        );
    }
}

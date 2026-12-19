package com.finova.emi.dto;

import com.finova.emi.LoanPayment;
import com.finova.emi.LoanPaymentMode;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LoanPaymentResponse(
        UUID id,
        String paymentReference,
        UUID loanId,
        String loanNumber,
        UUID emiScheduleId,
        Integer installmentNumber,
        UUID bankAccountId,
        String bankAccountNumber,
        UUID transactionId,
        String transactionReference,
        LoanPaymentMode paymentMode,
        BigDecimal principalPaid,
        BigDecimal interestPaid,
        BigDecimal penaltyPaid,
        BigDecimal totalPaid,
        Instant paidAt,
        boolean idempotentReplay
) {
    public static LoanPaymentResponse from(LoanPayment p, boolean idempotentReplay) {
        return new LoanPaymentResponse(
                p.getId(),
                p.getPaymentReference(),
                p.getLoan().getId(),
                p.getLoan().getLoanNumber(),
                p.getEmiSchedule() != null ? p.getEmiSchedule().getId() : null,
                p.getEmiSchedule() != null ? p.getEmiSchedule().getInstallmentNumber() : null,
                p.getBankAccount().getId(),
                p.getBankAccount().getAccountNumber(),
                p.getTransaction().getId(),
                p.getTransaction().getReferenceNumber(),
                p.getPaymentMode(),
                p.getPrincipalPaid(),
                p.getInterestPaid(),
                p.getPenaltyPaid(),
                p.getTotalPaid(),
                p.getPaidAt(),
                idempotentReplay
        );
    }
}

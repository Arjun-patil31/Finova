package com.finova.emi.dto;

import com.finova.emi.EmiSchedule;
import com.finova.emi.EmiStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record EmiScheduleResponse(
        UUID id,
        UUID loanId,
        String loanNumber,
        int installmentNumber,
        LocalDate dueDate,
        BigDecimal openingPrincipal,
        BigDecimal emiAmount,
        BigDecimal principalComponent,
        BigDecimal interestComponent,
        BigDecimal closingPrincipal,
        BigDecimal penaltyAmount,
        BigDecimal totalDueAmount,
        BigDecimal paidAmount,
        EmiStatus status,
        Instant paidAt
) {
    public static EmiScheduleResponse from(EmiSchedule s) {
        BigDecimal totalDue = s.getStatus() == EmiStatus.PAID
                ? BigDecimal.ZERO.setScale(2)
                : s.getEmiAmount().add(s.getPenaltyAmount()).subtract(s.getPaidAmount());
        return new EmiScheduleResponse(
                s.getId(),
                s.getLoan().getId(),
                s.getLoan().getLoanNumber(),
                s.getInstallmentNumber(),
                s.getDueDate(),
                s.getOpeningPrincipal(),
                s.getEmiAmount(),
                s.getPrincipalComponent(),
                s.getInterestComponent(),
                s.getClosingPrincipal(),
                s.getPenaltyAmount(),
                totalDue,
                s.getPaidAmount(),
                s.getStatus(),
                s.getPaidAt()
        );
    }
}

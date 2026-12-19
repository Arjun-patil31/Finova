package com.finova.emi.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record EarlyClosureQuoteResponse(
        UUID loanId,
        String loanNumber,
        BigDecimal outstandingPrincipal,
        BigDecimal dueInterest,
        BigDecimal unpaidPenalties,
        BigDecimal preclosureFee,
        BigDecimal totalPayable,
        BigDecimal futureInterestSaved,
        int remainingInstallments
) {
}

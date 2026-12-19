package com.finova.risk;

import java.math.BigDecimal;

public record RiskEvaluationInput(
        BigDecimal requestedAmount,
        BigDecimal annualInterestRate,
        int tenureMonths,
        BigDecimal monthlyIncome,
        BigDecimal minProductMonthlyIncome,
        BigDecimal existingMonthlyObligations,
        int simulatedCreditScore,
        String employmentType,
        int employmentYears,
        Integer priorClosedOrOnTimeLoans,
        Integer priorMissedEmis
) {
}

package com.finova.risk;

import java.math.BigDecimal;
import java.util.List;

public record RiskEvaluationResult(
        int totalScore,
        RiskCategory riskCategory,
        int incomeScore,
        int creditScorePoints,
        int employmentScore,
        int debtRatioScore,
        int repaymentHistoryScore,
        BigDecimal debtToIncomeRatio,
        BigDecimal estimatedMonthlyEmi,
        BigDecimal existingMonthlyObligations,
        BigDecimal remainingDisposableIncome,
        int simulatedCreditScore,
        boolean indicativeEligible,
        String eligibilityRecommendation,
        List<String> contributingFactors,
        String modelDisclaimer
) {
}

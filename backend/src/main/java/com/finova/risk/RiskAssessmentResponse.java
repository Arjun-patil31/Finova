package com.finova.risk;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public record RiskAssessmentResponse(
        UUID id,
        UUID loanApplicationId,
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
        String modelDisclaimer,
        Instant assessedAt
) {
    public static RiskAssessmentResponse from(RiskAssessment ra) {
        if (ra == null) {
            return null;
        }
        List<String> factors = ra.getContributingFactors() != null
                ? Arrays.asList(ra.getContributingFactors().split("\\n"))
                : List.of();
        return new RiskAssessmentResponse(
                ra.getId(),
                ra.getLoanApplicationId(),
                ra.getTotalScore(),
                ra.getRiskCategory(),
                ra.getIncomeScore(),
                ra.getCreditScorePoints(),
                ra.getEmploymentScore(),
                ra.getDebtRatioScore(),
                ra.getRepaymentHistoryScore(),
                ra.getDebtToIncomeRatio(),
                ra.getEstimatedMonthlyEmi(),
                ra.getExistingMonthlyObligations(),
                ra.getRemainingDisposableIncome(),
                ra.getSimulatedCreditScore(),
                ra.isIndicativeEligible(),
                ra.getEligibilityRecommendation(),
                factors,
                ra.getModelDisclaimer(),
                ra.getAssessedAt()
        );
    }
}

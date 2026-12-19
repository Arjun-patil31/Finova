package com.finova.risk;

import com.finova.common.EmiCalculatorUtils;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Rule-based 100-point credit risk demonstration model.
 * Uses only financial & employment stability indicators (no protected personal attributes).
 */
@Service
public class RiskScoringEngine {

    public static final String DEMO_DISCLAIMER =
            "Demonstration risk model only — not an actual financial credit assessment system. Final decision rests with a Loan Officer.";

    private final RiskEngineProperties properties;

    public RiskScoringEngine(RiskEngineProperties properties) {
        this.properties = properties;
    }

    public RiskEvaluationResult evaluate(RiskEvaluationInput input) {
        BigDecimal estimatedEmi = EmiCalculatorUtils.calculateMonthlyEmi(
                input.requestedAmount(), input.annualInterestRate(), input.tenureMonths()
        );
        BigDecimal obligations = input.existingMonthlyObligations() != null
                ? input.existingMonthlyObligations().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalMonthlyOutflow = obligations.add(estimatedEmi);
        BigDecimal dti = input.monthlyIncome().compareTo(BigDecimal.ZERO) > 0
                ? totalMonthlyOutflow.divide(input.monthlyIncome(), 4, RoundingMode.HALF_UP)
                : BigDecimal.ONE.setScale(4, RoundingMode.HALF_UP);

        BigDecimal disposableIncome = input.monthlyIncome()
                .subtract(totalMonthlyOutflow)
                .setScale(2, RoundingMode.HALF_UP);

        List<String> factors = new ArrayList<>();

        int incomeScore = scoreIncome(input.monthlyIncome(), factors);
        int creditPoints = scoreCredit(input.simulatedCreditScore(), factors);
        int employmentScore = scoreEmployment(input.employmentType(), input.employmentYears(), factors);
        int debtRatioScore = scoreDebtRatio(dti, factors);
        int repaymentScore = scoreRepaymentHistory(
                input.priorClosedOrOnTimeLoans(), input.priorMissedEmis(), factors
        );

        int totalScore = Math.min(100, Math.max(0,
                incomeScore + creditPoints + employmentScore + debtRatioScore + repaymentScore));

        RiskCategory category;
        if (totalScore >= properties.getLowRiskMinScore()) {
            category = RiskCategory.LOW_RISK;
        } else if (totalScore >= properties.getMediumRiskMinScore()) {
            category = RiskCategory.MEDIUM_RISK;
        } else {
            category = RiskCategory.HIGH_RISK;
        }

        boolean meetsProductIncome = input.minProductMonthlyIncome() == null
                || input.monthlyIncome().compareTo(input.minProductMonthlyIncome()) >= 0;
        boolean meetsDti = dti.compareTo(properties.getMaxDtiForEligibility()) <= 0;
        boolean positiveDisposable = disposableIncome.compareTo(BigDecimal.ZERO) > 0;
        boolean meetsScoreFloor = totalScore >= properties.getMediumRiskMinScore();

        boolean eligible = meetsProductIncome && meetsDti && positiveDisposable && meetsScoreFloor;

        String recommendation;
        if (!meetsProductIncome) {
            recommendation = "Not indicatively eligible: monthly income is below product minimum ("
                    + input.minProductMonthlyIncome() + ").";
        } else if (!positiveDisposable || !meetsDti) {
            recommendation = "Indicative caution: high debt-to-income ratio ("
                    + dti.multiply(BigDecimal.valueOf(100)).setScale(1, RoundingMode.HALF_UP) + "%).";
        } else if (category == RiskCategory.LOW_RISK) {
            recommendation = "Indicatively Eligible (Strong profile — recommended for officer verification).";
        } else if (eligible) {
            recommendation = "Indicatively Eligible (Moderate risk — subject to officer underwriting review).";
        } else {
            recommendation = "High Risk profile — requires manual officer review or reduced loan amount/longer tenure.";
        }

        return new RiskEvaluationResult(
                totalScore,
                category,
                incomeScore,
                creditPoints,
                employmentScore,
                debtRatioScore,
                repaymentScore,
                dti,
                estimatedEmi,
                obligations,
                disposableIncome,
                input.simulatedCreditScore(),
                eligible,
                recommendation,
                factors,
                DEMO_DISCLAIMER
        );
    }

    // 1. Monthly Income (Max 25 points)
    private int scoreIncome(BigDecimal monthlyIncome, List<String> factors) {
        double inc = monthlyIncome.doubleValue();
        int pts;
        if (inc >= 100000) {
            pts = 25;
            factors.add("Strong monthly income (>= ₹1,00,000): 25/25 pts");
        } else if (inc >= 60000) {
            pts = 20;
            factors.add("Healthy monthly income (₹60,000–₹99,999): 20/25 pts");
        } else if (inc >= 35000) {
            pts = 15;
            factors.add("Moderate monthly income (₹35,000–₹59,999): 15/25 pts");
        } else if (inc >= 20000) {
            pts = 10;
            factors.add("Entry-tier monthly income (₹20,000–₹34,999): 10/25 pts");
        } else {
            pts = 5;
            factors.add("Low monthly income (< ₹20,000): 5/25 pts");
        }
        return pts;
    }

    // 2. Simulated Credit Score (Max 30 points)
    private int scoreCredit(int creditScore, List<String> factors) {
        int pts;
        if (creditScore >= 780) {
            pts = 30;
            factors.add("Excellent simulated credit score (" + creditScore + "): 30/30 pts");
        } else if (creditScore >= 720) {
            pts = 24;
            factors.add("Good simulated credit score (" + creditScore + "): 24/30 pts");
        } else if (creditScore >= 660) {
            pts = 18;
            factors.add("Fair simulated credit score (" + creditScore + "): 18/30 pts");
        } else if (creditScore >= 600) {
            pts = 11;
            factors.add("Below-average simulated credit score (" + creditScore + "): 11/30 pts");
        } else {
            pts = 5;
            factors.add("Low simulated credit score (" + creditScore + "): 5/30 pts");
        }
        return pts;
    }

    // 3. Employment Stability (Max 15 points)
    private int scoreEmployment(String employmentType, int years, List<String> factors) {
        String normalized = employmentType != null ? employmentType.trim().toUpperCase() : "OTHER";
        int baseTypePts = switch (normalized) {
            case "SALARIED", "GOVERNMENT" -> 7;
            case "SELF_EMPLOYED", "BUSINESS" -> 5;
            default -> 3;
        };
        int tenurePts;
        if (years >= 5) {
            tenurePts = 8;
        } else if (years >= 2) {
            tenurePts = 6;
        } else if (years >= 1) {
            tenurePts = 4;
        } else {
            tenurePts = 2;
        }
        int total = Math.min(15, baseTypePts + tenurePts);
        factors.add("Employment stability (" + normalized + ", " + years + " yrs): " + total + "/15 pts");
        return total;
    }

    // 4. Debt Obligations / DTI (Max 20 points)
    private int scoreDebtRatio(BigDecimal dti, List<String> factors) {
        double ratio = dti.doubleValue();
        int pts;
        if (ratio <= 0.25) {
            pts = 20;
            factors.add("Low debt-to-income ratio (<= 25%): 20/20 pts");
        } else if (ratio <= 0.40) {
            pts = 15;
            factors.add("Manageable debt-to-income ratio (25%–40%): 15/20 pts");
        } else if (ratio <= 0.55) {
            pts = 9;
            factors.add("Elevated debt-to-income ratio (40%–55%): 9/20 pts");
        } else {
            pts = 2;
            factors.add("Excessive debt-to-income ratio (> 55%): 2/20 pts");
        }
        return pts;
    }

    // 5. Repayment History (Max 10 points; fair neutral baseline when no prior Finova history exists)
    private int scoreRepaymentHistory(Integer onTimeOrClosed, Integer missedEmis, List<String> factors) {
        int onTime = onTimeOrClosed != null ? onTimeOrClosed : 0;
        int missed = missedEmis != null ? missedEmis : 0;

        if (onTime == 0 && missed == 0) {
            int baseline = properties.getBaselineNewCustomerRepaymentScore();
            factors.add("No prior Finova loan history (neutral baseline applied): " + baseline + "/10 pts");
            return baseline;
        }

        if (missed == 0) {
            factors.add("Clean Finova repayment track record: 10/10 pts");
            return 10;
        }
        int pts = Math.max(0, 8 - (missed * 3));
        factors.add("Prior missed EMIs (" + missed + " recorded): " + pts + "/10 pts");
        return pts;
    }
}

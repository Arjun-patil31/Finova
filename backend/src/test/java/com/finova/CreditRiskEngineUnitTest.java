package com.finova;

import com.finova.common.EmiCalculatorUtils;
import com.finova.risk.RiskCategory;
import com.finova.risk.RiskEngineProperties;
import com.finova.risk.RiskEvaluationInput;
import com.finova.risk.RiskEvaluationResult;
import com.finova.risk.RiskScoringEngine;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CreditRiskEngineUnitTest {

    private RiskScoringEngine engine;

    @BeforeEach
    void setUp() {
        engine = new RiskScoringEngine(new RiskEngineProperties());
    }

    @Test
    void strongApplicantReceivesLowRiskAndHandlesMissingHistoryFairly() {
        RiskEvaluationInput input = new RiskEvaluationInput(
                new BigDecimal("300000.00"),
                new BigDecimal("11.50"),
                36,
                new BigDecimal("120000.00"),
                new BigDecimal("25000.00"),
                new BigDecimal("10000.00"),
                790,
                "SALARIED",
                5,
                0,
                0
        );

        RiskEvaluationResult result = engine.evaluate(input);

        assertThat(result.totalScore()).isGreaterThanOrEqualTo(75);
        assertThat(result.riskCategory()).isEqualTo(RiskCategory.LOW_RISK);
        assertThat(result.repaymentHistoryScore()).isEqualTo(6); // Fair neutral baseline, not 0
        assertThat(result.indicativeEligible()).isTrue();
        assertThat(result.estimatedMonthlyEmi()).isGreaterThan(BigDecimal.ZERO);
        assertThat(result.remainingDisposableIncome()).isGreaterThan(BigDecimal.ZERO);
        assertThat(result.modelDisclaimer()).contains("Demonstration");
    }

    @Test
    void highObligationLowScoreApplicantReceivesHighRisk() {
        RiskEvaluationInput input = new RiskEvaluationInput(
                new BigDecimal("1500000.00"),
                new BigDecimal("12.20"),
                24,
                new BigDecimal("45000.00"),
                new BigDecimal("50000.00"),
                new BigDecimal("25000.00"),
                550,
                "OTHER",
                0,
                1,
                3
        );

        RiskEvaluationResult result = engine.evaluate(input);

        assertThat(result.totalScore()).isLessThan(50);
        assertThat(result.riskCategory()).isEqualTo(RiskCategory.HIGH_RISK);
        assertThat(result.indicativeEligible()).isFalse();
    }

    @Test
    void zeroInterestEmiDividesPrincipalEvenly() {
        BigDecimal emi = EmiCalculatorUtils.calculateMonthlyEmi(
                new BigDecimal("120000.00"),
                BigDecimal.ZERO,
                12
        );
        assertThat(emi).isEqualByComparingTo("10000.00");
    }
}

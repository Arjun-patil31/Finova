package com.finova.risk;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "risk_assessments")
public class RiskAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "loan_application_id", nullable = false, unique = true)
    private UUID loanApplicationId;

    @Column(name = "total_score", nullable = false)
    private int totalScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_category", nullable = false, length = 20)
    private RiskCategory riskCategory;

    @Column(name = "income_score", nullable = false)
    private int incomeScore;

    @Column(name = "credit_score_points", nullable = false)
    private int creditScorePoints;

    @Column(name = "employment_score", nullable = false)
    private int employmentScore;

    @Column(name = "debt_ratio_score", nullable = false)
    private int debtRatioScore;

    @Column(name = "repayment_history_score", nullable = false)
    private int repaymentHistoryScore;

    @Column(name = "debt_to_income_ratio", nullable = false, precision = 8, scale = 4)
    private BigDecimal debtToIncomeRatio;

    @Column(name = "estimated_monthly_emi", nullable = false, precision = 19, scale = 2)
    private BigDecimal estimatedMonthlyEmi;

    @Column(name = "existing_monthly_obligations", nullable = false, precision = 19, scale = 2)
    private BigDecimal existingMonthlyObligations;

    @Column(name = "remaining_disposable_income", nullable = false, precision = 19, scale = 2)
    private BigDecimal remainingDisposableIncome;

    @Column(name = "simulated_credit_score", nullable = false)
    private int simulatedCreditScore;

    @Column(name = "indicative_eligible", nullable = false)
    private boolean indicativeEligible;

    @Column(name = "eligibility_recommendation", nullable = false, length = 255)
    private String eligibilityRecommendation;

    @Column(name = "contributing_factors", nullable = false, columnDefinition = "TEXT")
    private String contributingFactors;

    @Column(name = "model_disclaimer", nullable = false, length = 255)
    private String modelDisclaimer;

    @Column(name = "assessed_at", nullable = false)
    private Instant assessedAt = Instant.now();

    public static RiskAssessment fromResult(UUID applicationId, RiskEvaluationResult res) {
        RiskAssessment entity = new RiskAssessment();
        entity.setLoanApplicationId(applicationId);
        entity.applyResult(res);
        return entity;
    }

    public void applyResult(RiskEvaluationResult res) {
        this.totalScore = res.totalScore();
        this.riskCategory = res.riskCategory();
        this.incomeScore = res.incomeScore();
        this.creditScorePoints = res.creditScorePoints();
        this.employmentScore = res.employmentScore();
        this.debtRatioScore = res.debtRatioScore();
        this.repaymentHistoryScore = res.repaymentHistoryScore();
        this.debtToIncomeRatio = res.debtToIncomeRatio();
        this.estimatedMonthlyEmi = res.estimatedMonthlyEmi();
        this.existingMonthlyObligations = res.existingMonthlyObligations();
        this.remainingDisposableIncome = res.remainingDisposableIncome();
        this.simulatedCreditScore = res.simulatedCreditScore();
        this.indicativeEligible = res.indicativeEligible();
        this.eligibilityRecommendation = res.eligibilityRecommendation();
        this.contributingFactors = String.join("\n", res.contributingFactors());
        this.modelDisclaimer = res.modelDisclaimer();
        this.assessedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getLoanApplicationId() {
        return loanApplicationId;
    }

    public void setLoanApplicationId(UUID loanApplicationId) {
        this.loanApplicationId = loanApplicationId;
    }

    public int getTotalScore() {
        return totalScore;
    }

    public RiskCategory getRiskCategory() {
        return riskCategory;
    }

    public int getIncomeScore() {
        return incomeScore;
    }

    public int getCreditScorePoints() {
        return creditScorePoints;
    }

    public int getEmploymentScore() {
        return employmentScore;
    }

    public int getDebtRatioScore() {
        return debtRatioScore;
    }

    public int getRepaymentHistoryScore() {
        return repaymentHistoryScore;
    }

    public BigDecimal getDebtToIncomeRatio() {
        return debtToIncomeRatio;
    }

    public BigDecimal getEstimatedMonthlyEmi() {
        return estimatedMonthlyEmi;
    }

    public BigDecimal getExistingMonthlyObligations() {
        return existingMonthlyObligations;
    }

    public BigDecimal getRemainingDisposableIncome() {
        return remainingDisposableIncome;
    }

    public int getSimulatedCreditScore() {
        return simulatedCreditScore;
    }

    public boolean isIndicativeEligible() {
        return indicativeEligible;
    }

    public String getEligibilityRecommendation() {
        return eligibilityRecommendation;
    }

    public String getContributingFactors() {
        return contributingFactors;
    }

    public String getModelDisclaimer() {
        return modelDisclaimer;
    }

    public Instant getAssessedAt() {
        return assessedAt;
    }
}

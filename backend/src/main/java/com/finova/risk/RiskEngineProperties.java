package com.finova.risk;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "finova.risk")
public class RiskEngineProperties {

    private int lowRiskMinScore = 75;
    private int mediumRiskMinScore = 50;
    private BigDecimal maxDtiForEligibility = new BigDecimal("0.55");
    private int baselineNewCustomerRepaymentScore = 6;

    public int getLowRiskMinScore() {
        return lowRiskMinScore;
    }

    public void setLowRiskMinScore(int lowRiskMinScore) {
        this.lowRiskMinScore = lowRiskMinScore;
    }

    public int getMediumRiskMinScore() {
        return mediumRiskMinScore;
    }

    public void setMediumRiskMinScore(int mediumRiskMinScore) {
        this.mediumRiskMinScore = mediumRiskMinScore;
    }

    public BigDecimal getMaxDtiForEligibility() {
        return maxDtiForEligibility;
    }

    public void setMaxDtiForEligibility(BigDecimal maxDtiForEligibility) {
        this.maxDtiForEligibility = maxDtiForEligibility;
    }

    public int getBaselineNewCustomerRepaymentScore() {
        return baselineNewCustomerRepaymentScore;
    }

    public void setBaselineNewCustomerRepaymentScore(int baselineNewCustomerRepaymentScore) {
        this.baselineNewCustomerRepaymentScore = baselineNewCustomerRepaymentScore;
    }
}

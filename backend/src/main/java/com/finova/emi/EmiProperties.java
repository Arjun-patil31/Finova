package com.finova.emi;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "finova.emi")
public class EmiProperties {

    private BigDecimal latePenaltyRatePercent = new BigDecimal("2.00");
    private BigDecimal minLatePenaltyAmount = new BigDecimal("250.00");
    private BigDecimal earlyClosureFeePercent = new BigDecimal("0.00");
    private int dueWindowDays = 5;
    private boolean schedulerEnabled = true;

    public BigDecimal getLatePenaltyRatePercent() {
        return latePenaltyRatePercent;
    }

    public void setLatePenaltyRatePercent(BigDecimal latePenaltyRatePercent) {
        this.latePenaltyRatePercent = latePenaltyRatePercent;
    }

    public BigDecimal getMinLatePenaltyAmount() {
        return minLatePenaltyAmount;
    }

    public void setMinLatePenaltyAmount(BigDecimal minLatePenaltyAmount) {
        this.minLatePenaltyAmount = minLatePenaltyAmount;
    }

    public BigDecimal getEarlyClosureFeePercent() {
        return earlyClosureFeePercent;
    }

    public void setEarlyClosureFeePercent(BigDecimal earlyClosureFeePercent) {
        this.earlyClosureFeePercent = earlyClosureFeePercent;
    }

    public int getDueWindowDays() {
        return dueWindowDays;
    }

    public void setDueWindowDays(int dueWindowDays) {
        this.dueWindowDays = dueWindowDays;
    }

    public boolean isSchedulerEnabled() {
        return schedulerEnabled;
    }

    public void setSchedulerEnabled(boolean schedulerEnabled) {
        this.schedulerEnabled = schedulerEnabled;
    }
}

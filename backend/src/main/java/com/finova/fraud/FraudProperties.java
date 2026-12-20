package com.finova.fraud;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "finova.fraud")
public class FraudProperties {

    private BigDecimal largeTransferThreshold = new BigDecimal("75000.00");
    private int rapidTransactionWindowMinutes = 5;
    private int rapidTransactionCount = 3;
    private int failedTransferWindowMinutes = 15;
    private int failedTransferCount = 3;
    private int failedLoginAlertThreshold = 3;

    public BigDecimal getLargeTransferThreshold() {
        return largeTransferThreshold;
    }

    public void setLargeTransferThreshold(BigDecimal largeTransferThreshold) {
        this.largeTransferThreshold = largeTransferThreshold;
    }

    public int getRapidTransactionWindowMinutes() {
        return rapidTransactionWindowMinutes;
    }

    public void setRapidTransactionWindowMinutes(int rapidTransactionWindowMinutes) {
        this.rapidTransactionWindowMinutes = rapidTransactionWindowMinutes;
    }

    public int getRapidTransactionCount() {
        return rapidTransactionCount;
    }

    public void setRapidTransactionCount(int rapidTransactionCount) {
        this.rapidTransactionCount = rapidTransactionCount;
    }

    public int getFailedTransferWindowMinutes() {
        return failedTransferWindowMinutes;
    }

    public void setFailedTransferWindowMinutes(int failedTransferWindowMinutes) {
        this.failedTransferWindowMinutes = failedTransferWindowMinutes;
    }

    public int getFailedTransferCount() {
        return failedTransferCount;
    }

    public void setFailedTransferCount(int failedTransferCount) {
        this.failedTransferCount = failedTransferCount;
    }

    public int getFailedLoginAlertThreshold() {
        return failedLoginAlertThreshold;
    }

    public void setFailedLoginAlertThreshold(int failedLoginAlertThreshold) {
        this.failedLoginAlertThreshold = failedLoginAlertThreshold;
    }
}

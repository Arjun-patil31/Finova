package com.finova.common;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

public final class EmiCalculatorUtils {

    private static final MathContext MC = MathContext.DECIMAL128;

    private EmiCalculatorUtils() {
    }

    /**
     * Calculates fixed-rate reducing-balance monthly EMI:
     * EMI = P * R * (1 + R)^N / ((1 + R)^N - 1)
     * Handles zero-interest loans cleanly.
     */
    public static BigDecimal calculateMonthlyEmi(BigDecimal principal, BigDecimal annualRatePercent, int tenureMonths) {
        if (principal == null || principal.compareTo(BigDecimal.ZERO) <= 0 || tenureMonths <= 0) {
            throw new IllegalArgumentException("Principal and tenure must be positive.");
        }
        if (annualRatePercent == null || annualRatePercent.compareTo(BigDecimal.ZERO) == 0) {
            return principal.divide(BigDecimal.valueOf(tenureMonths), 2, RoundingMode.HALF_UP);
        }

        BigDecimal monthlyRate = annualRatePercent
                .divide(BigDecimal.valueOf(1200), MC);

        BigDecimal onePlusR = BigDecimal.ONE.add(monthlyRate, MC);
        BigDecimal factor = onePlusR.pow(tenureMonths, MC);
        BigDecimal numerator = principal.multiply(monthlyRate, MC).multiply(factor, MC);
        BigDecimal denominator = factor.subtract(BigDecimal.ONE, MC);

        return numerator.divide(denominator, 2, RoundingMode.HALF_UP);
    }
}

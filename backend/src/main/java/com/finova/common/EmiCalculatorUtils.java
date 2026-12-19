package com.finova.common;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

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
        if (annualRatePercent == null || annualRatePercent.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Annual interest rate cannot be negative.");
        }
        if (annualRatePercent.compareTo(BigDecimal.ZERO) == 0) {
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

    /**
     * Generates a complete fixed-rate reducing-balance amortization schedule.
     * Adjusts the final installment for rounding differences so closing principal is exact 0.00.
     */
    public static AmortizationPlan generateSchedule(
            BigDecimal principal,
            BigDecimal annualRatePercent,
            int tenureMonths,
            LocalDate firstDueDate
    ) {
        BigDecimal normalizedPrincipal = principal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal normalizedRate = (annualRatePercent == null ? BigDecimal.ZERO : annualRatePercent)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal monthlyEmi = calculateMonthlyEmi(normalizedPrincipal, normalizedRate, tenureMonths);
        boolean zeroInterest = normalizedRate.compareTo(BigDecimal.ZERO) == 0;
        BigDecimal monthlyRate = zeroInterest
                ? BigDecimal.ZERO
                : normalizedRate.divide(BigDecimal.valueOf(1200), MC);

        LocalDate anchorDate = firstDueDate != null ? firstDueDate : LocalDate.now().plusMonths(1);
        List<ScheduleLine> lines = new ArrayList<>(tenureMonths);
        BigDecimal remaining = normalizedPrincipal;
        BigDecimal totalInterest = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalPayable = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (int i = 1; i <= tenureMonths; i++) {
            BigDecimal opening = remaining;
            BigDecimal interest = zeroInterest
                    ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                    : opening.multiply(monthlyRate, MC).setScale(2, RoundingMode.HALF_UP);

            BigDecimal principalPart;
            BigDecimal installmentEmi;
            BigDecimal closing;

            if (i == tenureMonths) {
                principalPart = opening;
                installmentEmi = principalPart.add(interest).setScale(2, RoundingMode.HALF_UP);
                closing = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            } else {
                principalPart = monthlyEmi.subtract(interest).setScale(2, RoundingMode.HALF_UP);
                if (principalPart.compareTo(BigDecimal.ZERO) < 0) {
                    principalPart = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                }
                if (principalPart.compareTo(opening) > 0) {
                    principalPart = opening;
                }
                installmentEmi = principalPart.add(interest).setScale(2, RoundingMode.HALF_UP);
                closing = opening.subtract(principalPart).setScale(2, RoundingMode.HALF_UP);
            }

            totalInterest = totalInterest.add(interest);
            totalPayable = totalPayable.add(installmentEmi);
            remaining = closing;

            lines.add(new ScheduleLine(
                    i,
                    anchorDate.plusMonths(i - 1L),
                    opening,
                    installmentEmi,
                    principalPart,
                    interest,
                    closing
            ));
        }

        return new AmortizationPlan(
                normalizedPrincipal,
                normalizedRate,
                tenureMonths,
                monthlyEmi,
                totalInterest.setScale(2, RoundingMode.HALF_UP),
                totalPayable.setScale(2, RoundingMode.HALF_UP),
                lines
        );
    }

    public record ScheduleLine(
            int installmentNumber,
            LocalDate dueDate,
            BigDecimal openingPrincipal,
            BigDecimal emiAmount,
            BigDecimal principalComponent,
            BigDecimal interestComponent,
            BigDecimal closingPrincipal
    ) {
    }

    public record AmortizationPlan(
            BigDecimal principal,
            BigDecimal annualInterestRate,
            int tenureMonths,
            BigDecimal monthlyEmi,
            BigDecimal totalInterestPayable,
            BigDecimal totalPayable,
            List<ScheduleLine> schedule
    ) {
    }
}

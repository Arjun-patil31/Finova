package com.finova.loan.dto;

import com.finova.loan.LoanCategory;
import com.finova.loan.LoanType;
import java.math.BigDecimal;
import java.util.UUID;

public record LoanProductResponse(
        UUID id,
        String code,
        String name,
        LoanCategory category,
        String description,
        BigDecimal minAmount,
        BigDecimal maxAmount,
        BigDecimal annualInterestRate,
        BigDecimal minMonthlyIncome,
        int minTenureMonths,
        int maxTenureMonths,
        String eligibilityRequirements,
        boolean active
) {
    public static LoanProductResponse from(LoanType lt) {
        return new LoanProductResponse(
                lt.getId(),
                lt.getCode(),
                lt.getName(),
                lt.getCategory(),
                lt.getDescription(),
                lt.getMinAmount(),
                lt.getMaxAmount(),
                lt.getAnnualInterestRate(),
                lt.getMinMonthlyIncome(),
                lt.getMinTenureMonths(),
                lt.getMaxTenureMonths(),
                lt.getEligibilityRequirements(),
                lt.isActive()
        );
    }
}

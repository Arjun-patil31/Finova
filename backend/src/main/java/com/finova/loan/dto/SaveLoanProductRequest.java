package com.finova.loan.dto;

import com.finova.loan.LoanCategory;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record SaveLoanProductRequest(
        @NotBlank @Size(min = 3, max = 40)
        String code,

        @NotBlank @Size(min = 3, max = 100)
        String name,

        @NotNull
        LoanCategory category,

        @NotBlank @Size(max = 500)
        String description,

        @NotNull @DecimalMin("1000.00")
        BigDecimal minAmount,

        @NotNull @DecimalMin("1000.00")
        BigDecimal maxAmount,

        @NotNull @DecimalMin("0.00") @DecimalMax("40.00")
        BigDecimal annualInterestRate,

        @NotNull @DecimalMin("0.00")
        BigDecimal minMonthlyIncome,

        @Min(3) @Max(360)
        int minTenureMonths,

        @Min(3) @Max(360)
        int maxTenureMonths,

        @NotBlank @Size(max = 500)
        String eligibilityRequirements,

        Boolean active
) {
}

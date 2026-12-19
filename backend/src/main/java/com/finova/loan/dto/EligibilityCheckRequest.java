package com.finova.loan.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.UUID;

public record EligibilityCheckRequest(
        @NotNull(message = "Loan product ID is required")
        UUID loanTypeId,

        @NotNull @DecimalMin("1000.00")
        BigDecimal requestedAmount,

        @Min(3) @Max(360)
        int tenureMonths,

        @NotNull @DecimalMin("1000.00")
        BigDecimal monthlyIncome,

        @NotNull @DecimalMin("0.00")
        BigDecimal existingMonthlyObligations,

        @Min(300) @Max(900)
        int simulatedCreditScore,

        @NotBlank
        String employmentType,

        @Min(0) @Max(60)
        int employmentYears
) {
}

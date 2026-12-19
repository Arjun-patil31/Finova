package com.finova.loan.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record SubmitLoanApplicationRequest(
        @NotNull(message = "Loan product ID is required")
        UUID loanTypeId,

        UUID disbursementAccountId,

        @NotNull(message = "Requested loan amount is required")
        @DecimalMin("1000.00")
        BigDecimal requestedAmount,

        @Min(3) @Max(360)
        int tenureMonths,

        @NotBlank(message = "Loan purpose is required")
        @Size(min = 4, max = 255)
        String purpose,

        @NotBlank(message = "Employment type is required")
        @Size(max = 40)
        String employmentType,

        @Size(max = 150)
        String employerName,

        @Min(0) @Max(60)
        int employmentYears,

        @NotNull @DecimalMin("1000.00")
        BigDecimal monthlyIncome,

        @NotNull @DecimalMin("0.00")
        BigDecimal existingMonthlyObligations,

        @Min(300) @Max(900)
        int simulatedCreditScore
) {
}

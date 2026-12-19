package com.finova.emi.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record EmiCalculateRequest(
        @NotNull(message = "Principal amount is required")
        @DecimalMin(value = "1000.00", message = "Principal must be at least ₹1,000")
        @DecimalMax(value = "50000000.00", message = "Principal exceeds simulator ceiling")
        BigDecimal principal,

        @NotNull(message = "Annual interest rate is required")
        @DecimalMin(value = "0.00", message = "Interest rate cannot be negative")
        @DecimalMax(value = "40.00", message = "Interest rate cannot exceed 40%")
        BigDecimal annualInterestRate,

        @Min(value = 1, message = "Tenure must be at least 1 month")
        @Max(value = 360, message = "Tenure cannot exceed 360 months")
        int tenureMonths,

        LocalDate firstDueDate
) {
}

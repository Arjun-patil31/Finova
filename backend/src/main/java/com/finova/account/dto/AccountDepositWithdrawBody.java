package com.finova.account.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record AccountDepositWithdrawBody(
        @NotNull(message = "Amount is required")
        @DecimalMin(value = "1.00", message = "Amount must be at least 1.00")
        @DecimalMax(value = "1000000.00", message = "Amount cannot exceed 1,000,000.00")
        BigDecimal amount,

        @Size(max = 255)
        String description,

        @Size(max = 40)
        String category,

        @Size(max = 120)
        String idempotencyKey
) {
}

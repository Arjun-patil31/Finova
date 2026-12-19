package com.finova.transaction.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;

public record TransferRequest(
        @NotNull(message = "Source account ID is required")
        UUID sourceAccountId,

        String destinationAccountNumber,

        UUID beneficiaryId,

        @NotNull(message = "Transfer amount is required")
        @DecimalMin(value = "1.00", message = "Transfer amount must be at least 1.00")
        @DecimalMax(value = "1000000.00", message = "Single transfer cannot exceed 1,000,000.00")
        BigDecimal amount,

        @Size(max = 255)
        String description,

        @Size(max = 40)
        String category,

        @Size(max = 120)
        String idempotencyKey
) {
}

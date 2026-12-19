package com.finova.emi.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record PayEmiRequest(
        @NotNull(message = "Bank account ID is required")
        UUID accountId,
        UUID scheduleId,
        String idempotencyKey
) {
}

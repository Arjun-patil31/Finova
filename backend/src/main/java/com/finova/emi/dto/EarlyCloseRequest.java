package com.finova.emi.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record EarlyCloseRequest(
        @NotNull(message = "Bank account ID is required")
        UUID accountId,
        String idempotencyKey
) {
}

package com.finova.fraud.dto;

import com.finova.fraud.FraudAlertStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResolveFraudAlertRequest(
        @NotNull(message = "Resolution status is required")
        FraudAlertStatus status,

        @NotBlank(message = "Resolution notes are required")
        @Size(max = 500)
        String resolutionNotes
) {
}

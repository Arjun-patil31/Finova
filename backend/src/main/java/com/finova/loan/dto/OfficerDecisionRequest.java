package com.finova.loan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OfficerDecisionRequest(
        @NotBlank(message = "Reason or notes are required")
        @Size(min = 4, max = 500, message = "Reason must be between 4 and 500 characters")
        String reason
) {
}

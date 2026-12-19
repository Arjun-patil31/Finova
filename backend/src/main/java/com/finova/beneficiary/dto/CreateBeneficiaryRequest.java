package com.finova.beneficiary.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateBeneficiaryRequest(
        @NotBlank(message = "Beneficiary name is required")
        @Size(min = 2, max = 120)
        String beneficiaryName,

        @NotBlank(message = "Account number is required")
        @Size(min = 8, max = 24)
        String accountNumber,

        @NotBlank(message = "IFSC code is required")
        @Size(min = 4, max = 20)
        String ifscCode,

        @Size(max = 60)
        String nickname
) {
}

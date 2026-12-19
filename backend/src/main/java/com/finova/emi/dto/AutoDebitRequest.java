package com.finova.emi.dto;

import java.util.UUID;

public record AutoDebitRequest(
        boolean enabled,
        UUID repaymentAccountId
) {
}

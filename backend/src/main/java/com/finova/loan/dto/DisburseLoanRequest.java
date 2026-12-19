package com.finova.loan.dto;

import java.util.UUID;

public record DisburseLoanRequest(
        UUID disbursementAccountId
) {
}

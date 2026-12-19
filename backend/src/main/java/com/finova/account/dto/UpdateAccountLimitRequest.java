package com.finova.account.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record UpdateAccountLimitRequest(
        @NotNull(message = "Daily transfer limit is required")
        @DecimalMin(value = "1000.00", message = "Daily transfer limit must be at least 1,000.00")
        @DecimalMax(value = "1000000.00", message = "Daily transfer limit cannot exceed 1,000,000.00")
        BigDecimal dailyTransferLimit
) {
}

package com.finova.account.dto;

import com.finova.account.AccountStatus;
import com.finova.account.AccountType;
import com.finova.account.BankAccount;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BankAccountResponse(
        UUID id,
        UUID userId,
        String ownerName,
        String ownerEmail,
        String accountNumber,
        String ifscCode,
        AccountType accountType,
        AccountStatus status,
        BigDecimal balance,
        String currency,
        BigDecimal dailyTransferLimit,
        Instant closedAt,
        Instant createdAt
) {
    public static BankAccountResponse from(BankAccount account) {
        return new BankAccountResponse(
                account.getId(),
                account.getUser() != null ? account.getUser().getId() : null,
                account.getUser() != null ? account.getUser().getFullName() : "Finova System",
                account.getUser() != null ? account.getUser().getEmail() : null,
                account.getAccountNumber(),
                account.getIfscCode(),
                account.getAccountType(),
                account.getStatus(),
                account.getBalance(),
                account.getCurrency(),
                account.getDailyTransferLimit(),
                account.getClosedAt(),
                account.getCreatedAt()
        );
    }
}

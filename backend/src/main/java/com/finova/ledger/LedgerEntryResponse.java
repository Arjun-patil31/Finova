package com.finova.ledger;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LedgerEntryResponse(
        UUID id,
        UUID transactionId,
        UUID ledgerAccountId,
        String ledgerCode,
        String accountNumber,
        boolean systemAccount,
        LedgerEntryType entryType,
        BigDecimal amount,
        String currency,
        BigDecimal balanceAfter,
        String description,
        Instant createdAt
) {
    public static LedgerEntryResponse from(LedgerEntry entry) {
        LedgerAccount la = entry.getLedgerAccount();
        String acctNum = la.getBankAccount() != null ? la.getBankAccount().getAccountNumber() : la.getLedgerCode();
        boolean isSystem = la.getLedgerType() != LedgerAccountType.CUSTOMER_LIABILITY;
        return new LedgerEntryResponse(
                entry.getId(),
                entry.getTransactionId(),
                la.getId(),
                la.getLedgerCode(),
                acctNum,
                isSystem,
                entry.getEntryType(),
                entry.getAmount(),
                entry.getCurrency(),
                entry.getBalanceAfter(),
                entry.getDescription(),
                entry.getCreatedAt()
        );
    }
}

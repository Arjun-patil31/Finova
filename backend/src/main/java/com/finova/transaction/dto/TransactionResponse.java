package com.finova.transaction.dto;

import com.finova.transaction.Transaction;
import com.finova.transaction.TransactionStatus;
import com.finova.transaction.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransactionResponse(
        UUID id,
        String referenceNumber,
        UUID sourceAccountId,
        String sourceAccountNumber,
        UUID destinationAccountId,
        String destinationAccountNumber,
        TransactionType transactionType,
        TransactionStatus status,
        BigDecimal amount,
        String currency,
        String category,
        String description,
        String failureReason,
        String directionForUser,
        boolean idempotentReplay,
        Instant createdAt,
        Instant completedAt
) {
    public static TransactionResponse from(Transaction t, UUID viewerUserId, boolean idempotentReplay) {
        String direction = "NEUTRAL";
        if (viewerUserId != null) {
            boolean ownsSource = t.getSourceAccount() != null
                    && t.getSourceAccount().getUser().getId().equals(viewerUserId);
            boolean ownsDest = t.getDestinationAccount() != null
                    && t.getDestinationAccount().getUser().getId().equals(viewerUserId);
            if (ownsSource && ownsDest) {
                direction = "SELF";
            } else if (ownsSource) {
                direction = "DEBIT";
            } else if (ownsDest) {
                direction = "CREDIT";
            }
        }

        return new TransactionResponse(
                t.getId(),
                t.getReferenceNumber(),
                t.getSourceAccount() != null ? t.getSourceAccount().getId() : null,
                t.getSourceAccount() != null ? t.getSourceAccount().getAccountNumber() : "SYSTEM_CASH_VAULT",
                t.getDestinationAccount() != null ? t.getDestinationAccount().getId() : null,
                t.getDestinationAccount() != null ? t.getDestinationAccount().getAccountNumber() : "SYSTEM_CASH_VAULT",
                t.getTransactionType(),
                t.getStatus(),
                t.getAmount(),
                t.getCurrency(),
                t.getCategory(),
                t.getDescription(),
                t.getFailureReason(),
                direction,
                idempotentReplay,
                t.getCreatedAt(),
                t.getCompletedAt()
        );
    }
}

package com.finova.fraud.dto;

import com.finova.fraud.FraudAlert;
import com.finova.fraud.FraudAlertStatus;
import com.finova.fraud.FraudSeverity;
import java.time.Instant;
import java.util.UUID;

public record FraudAlertResponse(
        UUID id,
        String alertReference,
        UUID userId,
        String userEmail,
        String userFullName,
        UUID transactionId,
        String transactionReference,
        String ruleCode,
        String reason,
        FraudSeverity severity,
        FraudAlertStatus status,
        String resolutionNotes,
        UUID resolvedByUserId,
        Instant resolvedAt,
        Instant createdAt
) {
    public static FraudAlertResponse from(FraudAlert alert) {
        return new FraudAlertResponse(
                alert.getId(),
                alert.getAlertReference(),
                alert.getUser() != null ? alert.getUser().getId() : null,
                alert.getUser() != null ? alert.getUser().getEmail() : null,
                alert.getUser() != null ? alert.getUser().getFullName() : null,
                alert.getTransaction() != null ? alert.getTransaction().getId() : null,
                alert.getTransaction() != null ? alert.getTransaction().getReferenceNumber() : null,
                alert.getRuleCode(),
                alert.getReason(),
                alert.getSeverity(),
                alert.getStatus(),
                alert.getResolutionNotes(),
                alert.getResolvedByUserId(),
                alert.getResolvedAt(),
                alert.getCreatedAt()
        );
    }
}

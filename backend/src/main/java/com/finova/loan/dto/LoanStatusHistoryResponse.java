package com.finova.loan.dto;

import com.finova.loan.LoanApplicationStatus;
import com.finova.loan.LoanApplicationStatusHistory;
import java.time.Instant;
import java.util.UUID;

public record LoanStatusHistoryResponse(
        UUID id,
        LoanApplicationStatus fromStatus,
        LoanApplicationStatus toStatus,
        String changedByEmail,
        String notes,
        Instant createdAt
) {
    public static LoanStatusHistoryResponse from(LoanApplicationStatusHistory h) {
        return new LoanStatusHistoryResponse(
                h.getId(),
                h.getFromStatus(),
                h.getToStatus(),
                h.getChangedByEmail(),
                h.getNotes(),
                h.getCreatedAt()
        );
    }
}

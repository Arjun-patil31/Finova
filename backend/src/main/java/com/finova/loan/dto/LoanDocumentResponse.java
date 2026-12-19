package com.finova.loan.dto;

import com.finova.loan.LoanDocument;
import java.time.Instant;
import java.util.UUID;

public record LoanDocumentResponse(
        UUID id,
        UUID loanApplicationId,
        String documentType,
        String originalFilename,
        String contentType,
        long fileSizeBytes,
        boolean verified,
        Instant createdAt
) {
    public static LoanDocumentResponse from(LoanDocument doc) {
        return new LoanDocumentResponse(
                doc.getId(),
                doc.getLoanApplicationId(),
                doc.getDocumentType(),
                doc.getOriginalFilename(),
                doc.getContentType(),
                doc.getFileSizeBytes(),
                doc.isVerified(),
                doc.getCreatedAt()
        );
    }
}

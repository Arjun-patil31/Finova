package com.finova.kyc;

import com.finova.user.KycStatus;
import java.time.Instant;
import java.util.UUID;

public record KycDocumentResponse(
        UUID id,
        UUID userId,
        String customerName,
        String customerEmail,
        KycStatus customerKycStatus,
        KycDocumentCategory category,
        String originalFilename,
        String contentType,
        long fileSizeBytes,
        String documentNumberMasked,
        KycDocumentStatus status,
        String rejectionReason,
        Instant submittedAt,
        Instant reviewedAt
) {
    public static KycDocumentResponse from(KycDocument doc) {
        return new KycDocumentResponse(
                doc.getId(),
                doc.getUser().getId(),
                doc.getUser().getFullName(),
                doc.getUser().getEmail(),
                doc.getUser().getKycStatus(),
                doc.getCategory(),
                doc.getOriginalFilename(),
                doc.getContentType(),
                doc.getFileSizeBytes(),
                doc.getDocumentNumberMasked(),
                doc.getStatus(),
                doc.getRejectionReason(),
                doc.getSubmittedAt(),
                doc.getReviewedAt()
        );
    }
}

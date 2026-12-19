package com.finova.kyc;

import com.finova.audit.AuditOutcome;
import com.finova.audit.AuditService;
import com.finova.common.PrivateDocumentStorageService;
import com.finova.exception.BadRequestException;
import com.finova.exception.ResourceNotFoundException;
import com.finova.notification.NotificationService;
import com.finova.user.KycStatus;
import com.finova.user.User;
import com.finova.user.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class KycService {

    private final KycDocumentRepository kycDocumentRepository;
    private final UserRepository userRepository;
    private final PrivateDocumentStorageService storageService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public KycService(
            KycDocumentRepository kycDocumentRepository,
            UserRepository userRepository,
            PrivateDocumentStorageService storageService,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.kycDocumentRepository = kycDocumentRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional
    public KycDocumentResponse uploadDocument(
            UUID userId,
            KycDocumentCategory category,
            String documentNumberMasked,
            MultipartFile file
    ) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        PrivateDocumentStorageService.StoredDocumentResult stored = storageService.store(file, "kyc-" + userId);

        KycDocument doc = new KycDocument();
        doc.setUser(user);
        doc.setCategory(category);
        doc.setOriginalFilename(stored.originalFilename());
        doc.setStoredFilename(stored.storedFilename());
        doc.setContentType(stored.contentType());
        doc.setFileSizeBytes(stored.fileSizeBytes());
        doc.setDocumentNumberMasked(sanitizeMaskedNumber(documentNumberMasked));
        doc.setStatus(KycDocumentStatus.PENDING);
        doc.setSubmittedAt(Instant.now());

        KycDocument saved = kycDocumentRepository.save(doc);

        if (user.getKycStatus() != KycStatus.VERIFIED) {
            user.setKycStatus(KycStatus.PENDING);
            userRepository.save(user);
        }

        notificationService.createNotification(
                userId,
                "KYC Document Submitted",
                "Your " + category.name().replace('_', ' ') + " sample document has been queued for officer verification.",
                "KYC"
        );
        auditService.record(
                userId, user.getEmail(), "KYC_UPLOAD", "KYC_DOCUMENT",
                saved.getId().toString(), AuditOutcome.SUCCESS,
                "Uploaded KYC document (" + category + ")", null
        );

        return KycDocumentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<KycDocumentResponse> listMyDocuments(UUID userId) {
        return kycDocumentRepository.findByUserIdOrderBySubmittedAtDesc(userId).stream()
                .map(KycDocumentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public LoadedKycFile loadDocumentFile(UUID documentId, UUID requesterId, boolean isOfficerOrAdmin) {
        KycDocument doc = kycDocumentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("KYC document not found"));

        if (!isOfficerOrAdmin && !doc.getUser().getId().equals(requesterId)) {
            throw new ResourceNotFoundException("KYC document not found");
        }
        Resource resource = storageService.loadAsResource(doc.getStoredFilename());
        return new LoadedKycFile(resource, doc.getOriginalFilename(), doc.getContentType());
    }

    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    @Transactional(readOnly = true)
    public Page<KycDocumentResponse> listForOfficer(KycDocumentStatus status, Pageable pageable) {
        return kycDocumentRepository.findByOptionalStatus(status, pageable)
                .map(KycDocumentResponse::from);
    }

    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    @Transactional
    public KycDocumentResponse verifyDocument(UUID documentId, UUID officerId, String officerEmail) {
        KycDocument doc = kycDocumentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("KYC document not found"));

        if (doc.getStatus() == KycDocumentStatus.VERIFIED) {
            throw new BadRequestException("KYC document is already verified.");
        }

        doc.setStatus(KycDocumentStatus.VERIFIED);
        doc.setRejectionReason(null);
        doc.setReviewedByUserId(officerId);
        doc.setReviewedAt(Instant.now());
        KycDocument saved = kycDocumentRepository.save(doc);

        User customer = doc.getUser();
        customer.setKycStatus(KycStatus.VERIFIED);
        userRepository.save(customer);

        notificationService.createNotification(
                customer.getId(),
                "KYC Verification Approved",
                "Your KYC verification has been approved. You can now open bank accounts and apply for loans.",
                "KYC"
        );
        notificationService.sendEmailSafely(
                customer.getEmail(),
                "Finova KYC Approved",
                "Hello " + customer.getFirstName() + ", your simulated Finova KYC verification has been approved."
        );
        auditService.record(
                officerId, officerEmail, "KYC_VERIFY", "KYC_DOCUMENT",
                saved.getId().toString(), AuditOutcome.SUCCESS,
                "Verified KYC document for " + customer.getEmail(), null
        );

        return KycDocumentResponse.from(saved);
    }

    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    @Transactional
    public KycDocumentResponse rejectDocument(UUID documentId, UUID officerId, String officerEmail, String reason) {
        KycDocument doc = kycDocumentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("KYC document not found"));

        if (doc.getStatus() == KycDocumentStatus.VERIFIED) {
            throw new BadRequestException("Cannot reject an already verified KYC document.");
        }

        doc.setStatus(KycDocumentStatus.REJECTED);
        doc.setRejectionReason(reason.trim());
        doc.setReviewedByUserId(officerId);
        doc.setReviewedAt(Instant.now());
        KycDocument saved = kycDocumentRepository.save(doc);

        User customer = doc.getUser();
        if (!kycDocumentRepository.existsByUserIdAndStatus(customer.getId(), KycDocumentStatus.VERIFIED)) {
            customer.setKycStatus(KycStatus.REJECTED);
            userRepository.save(customer);
        }

        notificationService.createNotification(
                customer.getId(),
                "KYC Document Rejected",
                "Your " + doc.getCategory().name().replace('_', ' ') + " document was rejected: " + reason.trim(),
                "KYC"
        );
        notificationService.sendEmailSafely(
                customer.getEmail(),
                "Finova KYC Action Required",
                "Hello " + customer.getFirstName() + ", your KYC document requires resubmission. Reason: " + reason.trim()
        );
        auditService.record(
                officerId, officerEmail, "KYC_REJECT", "KYC_DOCUMENT",
                saved.getId().toString(), AuditOutcome.SUCCESS,
                "Rejected KYC document for " + customer.getEmail() + ": " + reason.trim(), null
        );

        return KycDocumentResponse.from(saved);
    }

    private String sanitizeMaskedNumber(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.length() > 60 ? trimmed.substring(0, 60) : trimmed;
    }

    public record LoadedKycFile(Resource resource, String originalFilename, String contentType) {
    }
}

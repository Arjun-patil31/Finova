package com.finova.loan;

import com.finova.account.AccountStatus;
import com.finova.account.BankAccount;
import com.finova.account.BankAccountRepository;
import com.finova.audit.AuditOutcome;
import com.finova.audit.AuditService;
import com.finova.common.PrivateDocumentStorageService;
import com.finova.emi.EmiScheduleRepository;
import com.finova.emi.EmiStatus;
import com.finova.exception.BadRequestException;
import com.finova.exception.ResourceNotFoundException;
import com.finova.kyc.KycDocumentRepository;
import com.finova.kyc.KycDocumentStatus;
import com.finova.notification.NotificationService;
import com.finova.risk.RiskAssessment;
import com.finova.risk.RiskAssessmentRepository;
import com.finova.risk.RiskAssessmentResponse;
import com.finova.risk.RiskCategory;
import com.finova.risk.RiskEvaluationInput;
import com.finova.risk.RiskEvaluationResult;
import com.finova.risk.RiskScoringEngine;
import com.finova.loan.dto.EligibilityCheckRequest;
import com.finova.loan.dto.LoanApplicationResponse;
import com.finova.loan.dto.LoanDocumentResponse;
import com.finova.loan.dto.LoanStatusHistoryResponse;
import com.finova.loan.dto.SubmitLoanApplicationRequest;
import com.finova.user.KycStatus;
import com.finova.user.User;
import com.finova.user.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class LoanApplicationService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter REF_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final LoanApplicationRepository applicationRepository;
    private final LoanTypeRepository loanTypeRepository;
    private final LoanDocumentRepository loanDocumentRepository;
    private final LoanApplicationStatusHistoryRepository statusHistoryRepository;
    private final RiskAssessmentRepository riskAssessmentRepository;
    private final BankAccountRepository bankAccountRepository;
    private final UserRepository userRepository;
    private final KycDocumentRepository kycDocumentRepository;
    private final RiskScoringEngine riskScoringEngine;
    private final PrivateDocumentStorageService storageService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final LoanRepository loanRepository;
    private final EmiScheduleRepository emiScheduleRepository;

    public LoanApplicationService(
            LoanApplicationRepository applicationRepository,
            LoanTypeRepository loanTypeRepository,
            LoanDocumentRepository loanDocumentRepository,
            LoanApplicationStatusHistoryRepository statusHistoryRepository,
            RiskAssessmentRepository riskAssessmentRepository,
            BankAccountRepository bankAccountRepository,
            UserRepository userRepository,
            KycDocumentRepository kycDocumentRepository,
            RiskScoringEngine riskScoringEngine,
            PrivateDocumentStorageService storageService,
            NotificationService notificationService,
            AuditService auditService,
            LoanRepository loanRepository,
            EmiScheduleRepository emiScheduleRepository
    ) {
        this.applicationRepository = applicationRepository;
        this.loanTypeRepository = loanTypeRepository;
        this.loanDocumentRepository = loanDocumentRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.riskAssessmentRepository = riskAssessmentRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.userRepository = userRepository;
        this.kycDocumentRepository = kycDocumentRepository;
        this.riskScoringEngine = riskScoringEngine;
        this.storageService = storageService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.loanRepository = loanRepository;
        this.emiScheduleRepository = emiScheduleRepository;
    }

    @Transactional(readOnly = true)
    public RiskEvaluationResult checkIndicativeEligibility(EligibilityCheckRequest req) {
        LoanType loanType = loanTypeRepository.findById(req.loanTypeId())
                .filter(LoanType::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Active loan product not found"));

        validateProductTerms(loanType, req.requestedAmount(), req.tenureMonths());

        RiskEvaluationInput input = new RiskEvaluationInput(
                req.requestedAmount().setScale(2, RoundingMode.HALF_UP),
                loanType.getAnnualInterestRate(),
                req.tenureMonths(),
                req.monthlyIncome().setScale(2, RoundingMode.HALF_UP),
                loanType.getMinMonthlyIncome(),
                req.existingMonthlyObligations().setScale(2, RoundingMode.HALF_UP),
                req.simulatedCreditScore(),
                req.employmentType(),
                req.employmentYears(),
                0,
                0
        );
        return riskScoringEngine.evaluate(input);
    }

    @Transactional
    public LoanApplicationResponse submitApplication(UUID userId, SubmitLoanApplicationRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        LoanType loanType = loanTypeRepository.findById(req.loanTypeId())
                .filter(LoanType::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Active loan product not found"));

        BigDecimal amount = req.requestedAmount().setScale(2, RoundingMode.HALF_UP);
        validateProductTerms(loanType, amount, req.tenureMonths());

        BankAccount disbursementAccount = null;
        if (req.disbursementAccountId() != null) {
            disbursementAccount = bankAccountRepository.findByIdAndUserId(req.disbursementAccountId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Disbursement bank account not found"));
            if (disbursementAccount.getStatus() != AccountStatus.ACTIVE) {
                throw new BadRequestException("Selected disbursement account must be ACTIVE.");
            }
        }

        LoanApplication app = new LoanApplication();
        app.setApplicationNumber(generateApplicationNumber());
        app.setUser(user);
        app.setLoanType(loanType);
        app.setDisbursementAccount(disbursementAccount);
        app.setRequestedAmount(amount);
        app.setTenureMonths(req.tenureMonths());
        // Snapshot product rate and name so future product updates never alter this application
        app.setAgreedInterestRate(loanType.getAnnualInterestRate());
        app.setAgreedLoanName(loanType.getName());
        app.setPurpose(req.purpose().trim());
        app.setEmploymentType(req.employmentType().trim().toUpperCase());
        app.setEmployerName(req.employerName() != null ? req.employerName().trim() : null);
        app.setEmploymentYears(req.employmentYears());
        app.setMonthlyIncome(req.monthlyIncome().setScale(2, RoundingMode.HALF_UP));
        app.setExistingMonthlyObligations(req.existingMonthlyObligations().setScale(2, RoundingMode.HALF_UP));
        app.setSimulatedCreditScore(req.simulatedCreditScore());
        app.setStatus(LoanApplicationStatus.PENDING);

        LoanApplication saved = applicationRepository.save(app);

        RiskEvaluationResult riskResult = evaluateForApplication(saved);
        RiskAssessment riskEntity = riskAssessmentRepository.save(RiskAssessment.fromResult(saved.getId(), riskResult));

        recordStatusHistory(saved.getId(), null, LoanApplicationStatus.PENDING, userId, user.getEmail(),
                "Loan application submitted by customer");

        notificationService.createNotification(
                userId,
                "Loan Application Submitted",
                "Your " + saved.getAgreedLoanName() + " application (" + saved.getApplicationNumber() + ") is now PENDING review.",
                "LOAN"
        );
        auditService.record(
                userId, user.getEmail(), "LOAN_APPLICATION_SUBMIT", "LOAN_APPLICATION",
                saved.getId().toString(), AuditOutcome.SUCCESS,
                "Submitted " + saved.getAgreedLoanName() + " application " + saved.getApplicationNumber() + " for ₹" + amount,
                null
        );

        return LoanApplicationResponse.from(
                saved,
                RiskAssessmentResponse.from(riskEntity),
                List.of(),
                listStatusHistory(saved.getId())
        );
    }

    @Transactional
    public LoanDocumentResponse uploadSupportingDocument(
            UUID userId,
            UUID applicationId,
            String documentType,
            MultipartFile file
    ) {
        LoanApplication app = applicationRepository.findByIdWithDetails(applicationId)
                .filter(a -> a.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));

        if (app.getStatus() == LoanApplicationStatus.REJECTED
                || app.getStatus() == LoanApplicationStatus.CANCELLED
                || app.getStatus() == LoanApplicationStatus.CLOSED) {
            throw new BadRequestException("Cannot upload documents for a " + app.getStatus() + " application.");
        }

        PrivateDocumentStorageService.StoredDocumentResult stored = storageService.store(file, "loan-" + applicationId);

        LoanDocument doc = new LoanDocument();
        doc.setLoanApplicationId(applicationId);
        doc.setUploadedByUserId(userId);
        doc.setDocumentType(documentType != null && !documentType.isBlank() ? documentType.trim().toUpperCase() : "SUPPORTING_DOCUMENT");
        doc.setOriginalFilename(stored.originalFilename());
        doc.setStoredFilename(stored.storedFilename());
        doc.setContentType(stored.contentType());
        doc.setFileSizeBytes(stored.fileSizeBytes());
        LoanDocument saved = loanDocumentRepository.save(doc);

        if (app.getStatus() == LoanApplicationStatus.DOCUMENTS_REQUIRED) {
            app.setStatus(LoanApplicationStatus.PENDING);
            applicationRepository.save(app);
            recordStatusHistory(
                    app.getId(), LoanApplicationStatus.DOCUMENTS_REQUIRED, LoanApplicationStatus.PENDING,
                    userId, app.getUser().getEmail(), "Customer uploaded requested supporting document"
            );
        }

        return LoanDocumentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<LoanApplicationResponse> listMyApplications(UUID userId) {
        return applicationRepository.findByUserIdWithDetails(userId).stream()
                .map(app -> toSummaryResponse(app, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public LoanApplicationResponse getMyApplication(UUID userId, UUID applicationId) {
        LoanApplication app = applicationRepository.findByIdWithDetails(applicationId)
                .filter(a -> a.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));
        return toSummaryResponse(app, true);
    }

    @Transactional
    public LoanApplicationResponse cancelMyApplication(UUID userId, UUID applicationId) {
        LoanApplication app = applicationRepository.findByIdWithDetails(applicationId)
                .filter(a -> a.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));

        if (app.getStatus() != LoanApplicationStatus.PENDING && app.getStatus() != LoanApplicationStatus.DOCUMENTS_REQUIRED) {
            throw new BadRequestException("Only PENDING or DOCUMENTS_REQUIRED applications can be cancelled.");
        }

        LoanApplicationStatus prev = app.getStatus();
        app.setStatus(LoanApplicationStatus.CANCELLED);
        app.setDecisionReason("Cancelled by applicant");
        LoanApplication saved = applicationRepository.save(app);

        recordStatusHistory(saved.getId(), prev, LoanApplicationStatus.CANCELLED, userId, app.getUser().getEmail(), "Cancelled by customer");
        auditService.record(
                userId, app.getUser().getEmail(), "LOAN_APPLICATION_CANCEL", "LOAN_APPLICATION",
                saved.getId().toString(), AuditOutcome.SUCCESS,
                "Cancelled application " + saved.getApplicationNumber(), null
        );
        return toSummaryResponse(saved, true);
    }

    @Transactional(readOnly = true)
    public LoadedLoanFile loadDocumentFile(UUID documentId, UUID requesterId, boolean isOfficerOrAdmin) {
        LoanDocument doc = loanDocumentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan document not found"));

        if (!isOfficerOrAdmin && !doc.getUploadedByUserId().equals(requesterId)) {
            throw new ResourceNotFoundException("Loan document not found");
        }
        Resource resource = storageService.loadAsResource(doc.getStoredFilename());
        return new LoadedLoanFile(resource, doc.getOriginalFilename(), doc.getContentType());
    }

    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    @Transactional(readOnly = true)
    public Page<LoanApplicationResponse> listApplicationsForStaff(LoanApplicationStatus status, Pageable pageable) {
        return applicationRepository.findByOptionalStatus(status, pageable)
                .map(app -> toSummaryResponse(app, false));
    }

    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    @Transactional(readOnly = true)
    public LoanApplicationResponse getApplicationForStaff(UUID applicationId) {
        LoanApplication app = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));
        return toSummaryResponse(app, true);
    }

    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    @Transactional
    public LoanApplicationResponse verifyApplication(UUID applicationId, UUID officerId, String officerEmail, String notes) {
        LoanApplication app = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));

        if (app.getStatus() != LoanApplicationStatus.PENDING && app.getStatus() != LoanApplicationStatus.DOCUMENTS_REQUIRED) {
            throw new BadRequestException("Only PENDING or DOCUMENTS_REQUIRED applications can be verified. Current: " + app.getStatus());
        }

        LoanApplicationStatus prev = app.getStatus();
        app.setStatus(LoanApplicationStatus.VERIFIED);
        app.setReviewedByUserId(officerId);
        app.setReviewedAt(Instant.now());
        if (notes != null && !notes.isBlank()) {
            app.setDecisionReason(notes.trim());
        }
        LoanApplication saved = applicationRepository.save(app);

        List<LoanDocument> docs = loanDocumentRepository.findByLoanApplicationIdOrderByCreatedAtDesc(applicationId);
        docs.forEach(d -> d.setVerified(true));
        loanDocumentRepository.saveAll(docs);

        recordStatusHistory(saved.getId(), prev, LoanApplicationStatus.VERIFIED, officerId, officerEmail,
                notes != null && !notes.isBlank() ? notes.trim() : "Application and supporting documents verified by loan officer");

        notificationService.createNotification(
                app.getUser().getId(),
                "Loan Application Verified",
                "Application " + saved.getApplicationNumber() + " has been verified and is queued for final approval.",
                "LOAN"
        );
        auditService.record(
                officerId, officerEmail, "LOAN_VERIFY", "LOAN_APPLICATION",
                saved.getId().toString(), AuditOutcome.SUCCESS,
                "Verified application " + saved.getApplicationNumber(), null
        );
        return toSummaryResponse(saved, true);
    }

    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    @Transactional
    public LoanApplicationResponse requestAdditionalDocuments(
            UUID applicationId, UUID officerId, String officerEmail, String reason
    ) {
        LoanApplication app = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));

        if (app.getStatus() != LoanApplicationStatus.PENDING && app.getStatus() != LoanApplicationStatus.VERIFIED) {
            throw new BadRequestException("Cannot request documents for an application in status: " + app.getStatus());
        }

        LoanApplicationStatus prev = app.getStatus();
        app.setStatus(LoanApplicationStatus.DOCUMENTS_REQUIRED);
        app.setDecisionReason(reason.trim());
        app.setReviewedByUserId(officerId);
        app.setReviewedAt(Instant.now());
        LoanApplication saved = applicationRepository.save(app);

        recordStatusHistory(saved.getId(), prev, LoanApplicationStatus.DOCUMENTS_REQUIRED, officerId, officerEmail, reason.trim());

        notificationService.createNotification(
                app.getUser().getId(),
                "Additional Loan Documents Requested",
                "Action needed for " + saved.getApplicationNumber() + ": " + reason.trim(),
                "LOAN"
        );
        auditService.record(
                officerId, officerEmail, "LOAN_REQUEST_DOCUMENTS", "LOAN_APPLICATION",
                saved.getId().toString(), AuditOutcome.SUCCESS,
                "Requested documents for " + saved.getApplicationNumber() + ": " + reason.trim(), null
        );
        return toSummaryResponse(saved, true);
    }

    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    @Transactional
    public LoanApplicationResponse recalculateRisk(UUID applicationId, UUID officerId, String officerEmail) {
        LoanApplication app = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));

        RiskEvaluationResult result = evaluateForApplication(app);
        RiskAssessment assessment = riskAssessmentRepository.findByLoanApplicationId(applicationId)
                .orElseGet(() -> RiskAssessment.fromResult(applicationId, result));
        assessment.applyResult(result);
        riskAssessmentRepository.save(assessment);

        auditService.record(
                officerId, officerEmail, "RISK_RECALCULATE", "LOAN_APPLICATION",
                app.getId().toString(), AuditOutcome.SUCCESS,
                "Recalculated risk score (" + result.totalScore() + " - " + result.riskCategory() + ") for " + app.getApplicationNumber(),
                null
        );
        return toSummaryResponse(app, true);
    }

    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    @Transactional
    public LoanApplicationResponse approveApplication(UUID applicationId, UUID officerId, String officerEmail, String notes) {
        LoanApplication app = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));

        if (app.getStatus() != LoanApplicationStatus.VERIFIED) {
            throw new BadRequestException("Loan application must be VERIFIED before approval. Current status: " + app.getStatus());
        }
        if (app.getUser().getKycStatus() != KycStatus.VERIFIED) {
            throw new BadRequestException("Applicant KYC must be VERIFIED before loan approval.");
        }

        app.setStatus(LoanApplicationStatus.APPROVED);
        app.setDecisionReason(notes != null && !notes.isBlank() ? notes.trim() : "Approved by loan officer");
        app.setReviewedByUserId(officerId);
        app.setReviewedAt(Instant.now());
        app.setApprovedAt(Instant.now());
        LoanApplication saved = applicationRepository.save(app);

        recordStatusHistory(saved.getId(), LoanApplicationStatus.VERIFIED, LoanApplicationStatus.APPROVED,
                officerId, officerEmail, saved.getDecisionReason());

        notificationService.createNotification(
                app.getUser().getId(),
                "Loan Application Approved!",
                "Congratulations! Your " + saved.getAgreedLoanName() + " (" + saved.getApplicationNumber() + ") for ₹" + saved.getRequestedAmount() + " has been APPROVED.",
                "LOAN"
        );
        notificationService.sendEmailSafely(
                app.getUser().getEmail(),
                "Finova Loan Application Approved",
                "Your Finova application " + saved.getApplicationNumber() + " has been approved."
        );
        auditService.record(
                officerId, officerEmail, "LOAN_APPROVE", "LOAN_APPLICATION",
                saved.getId().toString(), AuditOutcome.SUCCESS,
                "Approved loan " + saved.getApplicationNumber() + " for ₹" + saved.getRequestedAmount(), null
        );
        return toSummaryResponse(saved, true);
    }

    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    @Transactional
    public LoanApplicationResponse rejectApplication(UUID applicationId, UUID officerId, String officerEmail, String reason) {
        LoanApplication app = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));

        if (app.getStatus() != LoanApplicationStatus.PENDING
                && app.getStatus() != LoanApplicationStatus.DOCUMENTS_REQUIRED
                && app.getStatus() != LoanApplicationStatus.VERIFIED) {
            throw new BadRequestException("Cannot reject an application in status: " + app.getStatus());
        }

        LoanApplicationStatus prev = app.getStatus();
        app.setStatus(LoanApplicationStatus.REJECTED);
        app.setDecisionReason(reason.trim());
        app.setReviewedByUserId(officerId);
        app.setReviewedAt(Instant.now());
        LoanApplication saved = applicationRepository.save(app);

        recordStatusHistory(saved.getId(), prev, LoanApplicationStatus.REJECTED, officerId, officerEmail, reason.trim());

        notificationService.createNotification(
                app.getUser().getId(),
                "Loan Application Rejected",
                "Your " + saved.getAgreedLoanName() + " application (" + saved.getApplicationNumber() + ") was rejected: " + reason.trim(),
                "LOAN"
        );
        notificationService.sendEmailSafely(
                app.getUser().getEmail(),
                "Finova Loan Application Update",
                "Your Finova application " + saved.getApplicationNumber() + " was not approved. Reason: " + reason.trim()
        );
        auditService.record(
                officerId, officerEmail, "LOAN_REJECT", "LOAN_APPLICATION",
                saved.getId().toString(), AuditOutcome.SUCCESS,
                "Rejected loan " + saved.getApplicationNumber() + ": " + reason.trim(), null
        );
        return toSummaryResponse(saved, true);
    }

    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    @Transactional(readOnly = true)
    public Map<String, Object> getOfficerOverview() {
        long pending = applicationRepository.countByStatus(LoanApplicationStatus.PENDING);
        long docsRequired = applicationRepository.countByStatus(LoanApplicationStatus.DOCUMENTS_REQUIRED);
        long verified = applicationRepository.countByStatus(LoanApplicationStatus.VERIFIED);
        long approved = applicationRepository.countByStatus(LoanApplicationStatus.APPROVED);
        long rejected = applicationRepository.countByStatus(LoanApplicationStatus.REJECTED);

        long lowRisk = riskAssessmentRepository.countByRiskCategory(RiskCategory.LOW_RISK);
        long mediumRisk = riskAssessmentRepository.countByRiskCategory(RiskCategory.MEDIUM_RISK);
        long highRisk = riskAssessmentRepository.countByRiskCategory(RiskCategory.HIGH_RISK);
        long pendingKyc = kycDocumentRepository.countByStatus(KycDocumentStatus.PENDING);
        long activeLoans = loanRepository.countByStatus(LoanStatus.ACTIVE);
        long closedLoans = loanRepository.countByStatus(LoanStatus.CLOSED);
        long overdueEmis = emiScheduleRepository.countByStatus(EmiStatus.OVERDUE);

        return Map.ofEntries(
                Map.entry("pendingApplications", pending + docsRequired),
                Map.entry("awaitingVerification", pending),
                Map.entry("documentsRequired", docsRequired),
                Map.entry("verifiedAwaitingApproval", verified),
                Map.entry("approvedLoans", approved),
                Map.entry("rejectedLoans", rejected),
                Map.entry("activeLoans", activeLoans),
                Map.entry("closedLoans", closedLoans),
                Map.entry("overdueEmis", overdueEmis),
                Map.entry("totalDisbursedAmount", loanRepository.sumTotalDisbursedPrincipal()),
                Map.entry("totalOutstandingAmount", loanRepository.sumActiveOutstandingPrincipal()),
                Map.entry("highRiskApplications", highRisk),
                Map.entry("pendingKycReviews", pendingKyc),
                Map.entry("riskPoolSummary", Map.of(
                        "LOW_RISK", lowRisk,
                        "MEDIUM_RISK", mediumRisk,
                        "HIGH_RISK", highRisk
                ))
        );
    }

    private RiskEvaluationResult evaluateForApplication(LoanApplication app) {
        RiskEvaluationInput input = new RiskEvaluationInput(
                app.getRequestedAmount(),
                app.getAgreedInterestRate(),
                app.getTenureMonths(),
                app.getMonthlyIncome(),
                app.getLoanType().getMinMonthlyIncome(),
                app.getExistingMonthlyObligations(),
                app.getSimulatedCreditScore(),
                app.getEmploymentType(),
                app.getEmploymentYears(),
                0,
                0
        );
        return riskScoringEngine.evaluate(input);
    }

    private LoanApplicationResponse toSummaryResponse(LoanApplication app, boolean includeChildren) {
        RiskAssessmentResponse risk = riskAssessmentRepository.findByLoanApplicationId(app.getId())
                .map(RiskAssessmentResponse::from)
                .orElse(null);
        List<LoanDocumentResponse> docs = includeChildren
                ? loanDocumentRepository.findByLoanApplicationIdOrderByCreatedAtDesc(app.getId()).stream()
                        .map(LoanDocumentResponse::from).toList()
                : List.of();
        List<LoanStatusHistoryResponse> history = includeChildren ? listStatusHistory(app.getId()) : List.of();
        return LoanApplicationResponse.from(app, risk, docs, history);
    }

    private List<LoanStatusHistoryResponse> listStatusHistory(UUID applicationId) {
        return statusHistoryRepository.findByLoanApplicationIdOrderByCreatedAtAsc(applicationId).stream()
                .map(LoanStatusHistoryResponse::from)
                .toList();
    }

    private void recordStatusHistory(
            UUID applicationId,
            LoanApplicationStatus from,
            LoanApplicationStatus to,
            UUID actorId,
            String actorEmail,
            String notes
    ) {
        LoanApplicationStatusHistory h = new LoanApplicationStatusHistory();
        h.setLoanApplicationId(applicationId);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setChangedByUserId(actorId);
        h.setChangedByEmail(actorEmail);
        h.setNotes(notes);
        statusHistoryRepository.save(h);
    }

    private void validateProductTerms(LoanType loanType, BigDecimal amount, int tenureMonths) {
        if (amount.compareTo(loanType.getMinAmount()) < 0 || amount.compareTo(loanType.getMaxAmount()) > 0) {
            throw new BadRequestException(
                    "Requested amount must be between ₹" + loanType.getMinAmount() + " and ₹" + loanType.getMaxAmount()
                            + " for " + loanType.getName() + "."
            );
        }
        if (tenureMonths < loanType.getMinTenureMonths() || tenureMonths > loanType.getMaxTenureMonths()) {
            throw new BadRequestException(
                    "Tenure must be between " + loanType.getMinTenureMonths() + " and " + loanType.getMaxTenureMonths()
                            + " months for " + loanType.getName() + "."
            );
        }
    }

    private String generateApplicationNumber() {
        return "LN-" + REF_DATE_FMT.format(Instant.now()) + "-" + (100000 + RANDOM.nextInt(900000));
    }

    public record LoadedLoanFile(Resource resource, String originalFilename, String contentType) {
    }
}

package com.finova.fraud;

import com.finova.audit.AuditOutcome;
import com.finova.audit.AuditService;
import com.finova.exception.BadRequestException;
import com.finova.exception.ResourceNotFoundException;
import com.finova.fraud.dto.FraudAlertResponse;
import com.finova.fraud.dto.ResolveFraudAlertRequest;
import com.finova.notification.NotificationService;
import com.finova.transaction.Transaction;
import com.finova.transaction.TransactionRepository;
import com.finova.user.User;
import com.finova.user.UserRepository;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FraudDetectionService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter REF_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final FraudAlertRepository alertRepository;
    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final FraudProperties fraudProperties;

    public FraudDetectionService(
            FraudAlertRepository alertRepository,
            UserRepository userRepository,
            TransactionRepository transactionRepository,
            NotificationService notificationService,
            AuditService auditService,
            FraudProperties fraudProperties
    ) {
        this.alertRepository = alertRepository;
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.fraudProperties = fraudProperties;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void evaluateSuccessfulTransaction(UUID userId, Transaction txn) {
        User user = userRepository.findById(userId).orElse(null);
        BigDecimal threshold = fraudProperties.getLargeTransferThreshold();

        if (txn.getAmount().compareTo(threshold) >= 0) {
            FraudSeverity severity = txn.getAmount().compareTo(threshold.multiply(BigDecimal.valueOf(2))) >= 0
                    ? FraudSeverity.HIGH
                    : FraudSeverity.MEDIUM;
            createAlert(
                    user,
                    txn,
                    "LARGE_TRANSFER",
                    "Simulated transaction " + txn.getReferenceNumber() + " of ₹" + txn.getAmount()
                            + " exceeded monitoring threshold (₹" + threshold + "). Marked suspicious for review.",
                    severity
            );
        }

        Instant since = Instant.now().minus(fraudProperties.getRapidTransactionWindowMinutes(), ChronoUnit.MINUTES);
        long recentOutgoing = transactionRepository.countRecentOutgoingByUser(userId, since);
        if (recentOutgoing >= fraudProperties.getRapidTransactionCount()) {
            createAlert(
                    user,
                    txn,
                    "RAPID_TRANSACTIONS",
                    "Detected " + recentOutgoing + " rapid outgoing transactions within "
                            + fraudProperties.getRapidTransactionWindowMinutes() + " minutes (latest ref: "
                            + txn.getReferenceNumber() + ").",
                    FraudSeverity.MEDIUM
            );
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailedTransactionAndCheck(UUID userId, UUID failedTxnId, boolean dailyLimitViolation) {
        User user = userRepository.findById(userId).orElse(null);
        Transaction txn = failedTxnId != null ? transactionRepository.findById(failedTxnId).orElse(null) : null;

        if (dailyLimitViolation) {
            createAlert(
                    user,
                    txn,
                    "DAILY_LIMIT_BREACH",
                    "Attempted outgoing transfer/withdrawal exceeded daily account limit"
                            + (txn != null ? " (Ref: " + txn.getReferenceNumber() + ")" : "") + ".",
                    FraudSeverity.HIGH
            );
        }

        Instant since = Instant.now().minus(fraudProperties.getFailedTransferWindowMinutes(), ChronoUnit.MINUTES);
        long failedCount = transactionRepository.countRecentFailedByUser(userId, since);
        if (failedCount >= fraudProperties.getFailedTransferCount()) {
            createAlert(
                    user,
                    txn,
                    "REPEATED_FAILED_TRANSFERS",
                    "Detected " + failedCount + " failed transaction attempts within "
                            + fraudProperties.getFailedTransferWindowMinutes() + " minutes.",
                    FraudSeverity.MEDIUM
            );
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailedLoginAlert(UUID userId, int attempts, boolean lockedNow) {
        if (attempts < fraudProperties.getFailedLoginAlertThreshold()) {
            return;
        }
        User user = userRepository.findById(userId).orElse(null);
        FraudSeverity severity = lockedNow ? FraudSeverity.HIGH : FraudSeverity.MEDIUM;
        String reason = lockedNow
                ? "Repeated failed login attempts (" + attempts + ") triggered automatic account lockout."
                : "Suspicious repeated failed login attempts (" + attempts + ") detected on account.";
        createAlert(user, null, "REPEATED_FAILED_LOGINS", reason, severity);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Page<FraudAlertResponse> listAlerts(FraudAlertStatus status, FraudSeverity severity, Pageable pageable) {
        return alertRepository.findByFilters(status, severity, pageable)
                .map(FraudAlertResponse::from);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public FraudAlertResponse resolveAlert(
            UUID alertId, UUID adminId, String adminEmail, ResolveFraudAlertRequest request
    ) {
        FraudAlert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new ResourceNotFoundException("Fraud alert not found"));
        if (request.status() == FraudAlertStatus.OPEN) {
            throw new BadRequestException("Select UNDER_REVIEW, RESOLVED_SUSPICIOUS, CONFIRMED_FRAUD, or DISMISSED.");
        }

        alert.setStatus(request.status());
        alert.setResolutionNotes(request.resolutionNotes().trim());
        alert.setResolvedByUserId(adminId);
        alert.setResolvedAt(Instant.now());
        FraudAlert saved = alertRepository.save(alert);

        if (saved.getUser() != null && saved.getStatus() == FraudAlertStatus.CONFIRMED_FRAUD) {
            notificationService.createNotification(
                    saved.getUser().getId(),
                    "Security Alert: Confirmed Fraud Investigation",
                    "Alert " + saved.getAlertReference() + " has been flagged as confirmed suspicious/fraud activity. "
                            + "Please contact support immediately.",
                    "SECURITY"
            );
        }

        auditService.record(
                adminId,
                adminEmail,
                "FRAUD_ALERT_RESOLVE",
                "FRAUD_ALERT",
                saved.getId().toString(),
                AuditOutcome.SUCCESS,
                "Resolved fraud alert " + saved.getAlertReference() + " as " + saved.getStatus()
                        + ": " + saved.getResolutionNotes(),
                null
        );
        return FraudAlertResponse.from(saved);
    }

    private void createAlert(User user, Transaction txn, String ruleCode, String reason, FraudSeverity severity) {
        FraudAlert alert = new FraudAlert();
        alert.setAlertReference("FRD-" + REF_DATE_FMT.format(Instant.now()) + "-" + (100000 + RANDOM.nextInt(900000)));
        alert.setUser(user);
        alert.setTransaction(txn);
        alert.setRuleCode(ruleCode);
        alert.setReason(reason != null && reason.length() > 500 ? reason.substring(0, 500) : reason);
        alert.setSeverity(severity);
        alert.setStatus(FraudAlertStatus.OPEN);
        alertRepository.save(alert);
    }
}

package com.finova.emi;

import com.finova.account.AccountStatus;
import com.finova.account.BankAccount;
import com.finova.account.BankAccountRepository;
import com.finova.audit.AuditOutcome;
import com.finova.audit.AuditService;
import com.finova.emi.dto.AutoDebitRequest;
import com.finova.emi.dto.EarlyCloseRequest;
import com.finova.emi.dto.EarlyClosureQuoteResponse;
import com.finova.emi.dto.EmiScheduleResponse;
import com.finova.emi.dto.LoanPaymentResponse;
import com.finova.emi.dto.LoanResponse;
import com.finova.emi.dto.PayEmiRequest;
import com.finova.exception.BadRequestException;
import com.finova.exception.ConflictException;
import com.finova.exception.ResourceNotFoundException;
import com.finova.ledger.LedgerService;
import com.finova.loan.Loan;
import com.finova.loan.LoanApplication;
import com.finova.loan.LoanApplicationRepository;
import com.finova.loan.LoanApplicationStatus;
import com.finova.loan.LoanApplicationStatusHistory;
import com.finova.loan.LoanApplicationStatusHistoryRepository;
import com.finova.loan.LoanRepository;
import com.finova.loan.LoanStatus;
import com.finova.notification.NotificationService;
import com.finova.transaction.Transaction;
import com.finova.transaction.TransactionFailureService;
import com.finova.transaction.TransactionRepository;
import com.finova.transaction.TransactionStatus;
import com.finova.transaction.TransactionType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoanRepaymentService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter REF_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final LoanRepository loanRepository;
    private final EmiScheduleRepository emiScheduleRepository;
    private final LoanPaymentRepository loanPaymentRepository;
    private final LoanApplicationRepository applicationRepository;
    private final LoanApplicationStatusHistoryRepository statusHistoryRepository;
    private final BankAccountRepository bankAccountRepository;
    private final TransactionRepository transactionRepository;
    private final TransactionFailureService failureService;
    private final LedgerService ledgerService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final EmiProperties emiProperties;

    public LoanRepaymentService(
            LoanRepository loanRepository,
            EmiScheduleRepository emiScheduleRepository,
            LoanPaymentRepository loanPaymentRepository,
            LoanApplicationRepository applicationRepository,
            LoanApplicationStatusHistoryRepository statusHistoryRepository,
            BankAccountRepository bankAccountRepository,
            TransactionRepository transactionRepository,
            TransactionFailureService failureService,
            LedgerService ledgerService,
            NotificationService notificationService,
            AuditService auditService,
            EmiProperties emiProperties
    ) {
        this.loanRepository = loanRepository;
        this.emiScheduleRepository = emiScheduleRepository;
        this.loanPaymentRepository = loanPaymentRepository;
        this.applicationRepository = applicationRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.transactionRepository = transactionRepository;
        this.failureService = failureService;
        this.ledgerService = ledgerService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.emiProperties = emiProperties;
    }

    @Transactional(readOnly = true)
    public List<LoanResponse> listMyLoans(UUID userId) {
        return loanRepository.findByUserIdWithDetails(userId).stream()
                .map(LoanResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public LoanResponse getLoan(UUID requesterId, boolean isStaff, UUID loanId) {
        Loan loan = loanRepository.findByIdWithDetails(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found"));
        if (!isStaff && !loan.getUser().getId().equals(requesterId)) {
            throw new ResourceNotFoundException("Loan not found");
        }
        return LoanResponse.from(loan);
    }

    @Transactional(readOnly = true)
    public List<EmiScheduleResponse> getLoanSchedule(UUID requesterId, boolean isStaff, UUID loanId) {
        Loan loan = loanRepository.findByIdWithDetails(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found"));
        if (!isStaff && !loan.getUser().getId().equals(requesterId)) {
            throw new ResourceNotFoundException("Loan not found");
        }
        return emiScheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(loanId).stream()
                .map(EmiScheduleResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LoanPaymentResponse> listMyPayments(UUID userId) {
        return loanPaymentRepository.findByUserIdWithDetails(userId).stream()
                .map(p -> LoanPaymentResponse.from(p, false))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LoanPaymentResponse> listLoanPayments(UUID requesterId, boolean isStaff, UUID loanId) {
        Loan loan = loanRepository.findByIdWithDetails(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found"));
        if (!isStaff && !loan.getUser().getId().equals(requesterId)) {
            throw new ResourceNotFoundException("Loan not found");
        }
        return loanPaymentRepository.findByLoanIdWithDetails(loanId).stream()
                .map(p -> LoanPaymentResponse.from(p, false))
                .toList();
    }

    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    @Transactional(readOnly = true)
    public Page<LoanResponse> listLoansForStaff(LoanStatus status, Pageable pageable) {
        return loanRepository.findByOptionalStatus(status, pageable)
                .map(LoanResponse::from);
    }

    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    @Transactional(readOnly = true)
    public List<EmiScheduleResponse> listOverdueEmisForStaff() {
        return emiScheduleRepository.findAllOverdueWithDetails().stream()
                .map(EmiScheduleResponse::from)
                .toList();
    }

    @Transactional
    public LoanResponse updateAutoDebit(UUID userId, UUID loanId, AutoDebitRequest request) {
        Loan loan = loanRepository.findByIdForUpdate(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found"));
        if (!loan.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Loan not found");
        }
        if (loan.getStatus() != LoanStatus.ACTIVE) {
            throw new BadRequestException("Auto-debit can only be configured for ACTIVE loans.");
        }

        if (request.repaymentAccountId() != null) {
            BankAccount acc = bankAccountRepository.findByIdAndUserId(request.repaymentAccountId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Repayment bank account not found"));
            if (acc.getStatus() != AccountStatus.ACTIVE) {
                throw new BadRequestException("Selected repayment account must be ACTIVE.");
            }
            loan.setRepaymentAccount(acc);
        }

        loan.setAutoDebitEnabled(request.enabled());
        loan.setAutoDebitConsentAt(request.enabled() ? Instant.now() : null);
        Loan saved = loanRepository.save(loan);

        notificationService.createNotification(
                userId,
                request.enabled() ? "EMI Auto-Debit Enabled" : "EMI Auto-Debit Disabled",
                "Automatic EMI deduction is now " + (request.enabled() ? "ENABLED" : "DISABLED")
                        + " for loan " + saved.getLoanNumber() + ".",
                "LOAN"
        );
        auditService.record(
                userId, saved.getUser().getEmail(), "LOAN_AUTO_DEBIT_UPDATE", "LOAN",
                saved.getId().toString(), AuditOutcome.SUCCESS,
                "Set autoDebitEnabled=" + request.enabled() + " on loan " + saved.getLoanNumber(), null
        );
        return LoanResponse.from(loanRepository.findByIdWithDetails(saved.getId()).orElse(saved));
    }

    @Transactional(readOnly = true)
    public EarlyClosureQuoteResponse getEarlyClosureQuote(UUID userId, UUID loanId) {
        Loan loan = loanRepository.findByIdWithDetails(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found"));
        if (!loan.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Loan not found");
        }
        if (loan.getStatus() != LoanStatus.ACTIVE) {
            throw new BadRequestException("Loan is already CLOSED.");
        }

        List<EmiSchedule> unpaid = emiScheduleRepository.findUnpaidByLoanId(loanId);
        return computeEarlyClosureQuote(loan, unpaid);
    }

    @Transactional(readOnly = true)
    public Optional<LoanPaymentResponse> findIdempotentPaymentReplay(UUID userId, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return Optional.empty();
        }
        return loanPaymentRepository.findByUserIdAndIdempotencyKey(userId, idempotencyKey.trim())
                .map(p -> LoanPaymentResponse.from(p, true));
    }

    @Transactional
    public LoanPaymentResponse executeEmiPayment(
            UUID borrowerId,
            UUID loanId,
            PayEmiRequest request,
            LoanPaymentMode mode,
            String idempotencyKey
    ) {
        String key = normalizeKey(idempotencyKey);
        if (key != null) {
            Optional<LoanPaymentResponse> replay = findIdempotentPaymentReplay(borrowerId, key);
            if (replay.isPresent()) {
                return replay.get();
            }
        }

        Loan loan = loanRepository.findByIdForUpdate(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found"));
        if (!loan.getUser().getId().equals(borrowerId)) {
            throw new ResourceNotFoundException("Loan not found");
        }
        if (loan.getStatus() != LoanStatus.ACTIVE) {
            throw new BadRequestException("Payments can only be made on ACTIVE loans.");
        }

        BankAccount account = bankAccountRepository.findByIdForUpdate(request.accountId())
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
        if (!account.getUser().getId().equals(borrowerId)) {
            throw new ResourceNotFoundException("Bank account not found");
        }
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Selected repayment bank account must be ACTIVE. Current status: " + account.getStatus());
        }

        List<EmiSchedule> unpaid = emiScheduleRepository.findUnpaidByLoanIdForUpdate(loanId);
        if (unpaid.isEmpty()) {
            throw new BadRequestException("No unpaid installments remain for this loan.");
        }

        EmiSchedule target = unpaid.get(0);
        if (request.scheduleId() != null && !request.scheduleId().equals(target.getId())) {
            EmiSchedule requested = emiScheduleRepository.findById(request.scheduleId())
                    .filter(s -> s.getLoan().getId().equals(loanId))
                    .orElseThrow(() -> new ResourceNotFoundException("EMI installment not found"));
            if (requested.getStatus() == EmiStatus.PAID) {
                throw new ConflictException("Installment #" + requested.getInstallmentNumber() + " has already been paid.");
            }
            throw new BadRequestException("Installments must be paid in order. Next unpaid installment is #"
                    + target.getInstallmentNumber() + ".");
        }

        BigDecimal principalPart = target.getPrincipalComponent().setScale(2, RoundingMode.HALF_UP);
        BigDecimal interestPart = target.getInterestComponent().setScale(2, RoundingMode.HALF_UP);
        BigDecimal penaltyPart = target.getPenaltyAmount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalDue = target.getEmiAmount().add(penaltyPart).subtract(target.getPaidAmount()).setScale(2, RoundingMode.HALF_UP);

        String desc = (mode == LoanPaymentMode.AUTO_DEBIT ? "Auto-debit " : "Manual ")
                + "EMI #" + target.getInstallmentNumber() + " for loan " + loan.getLoanNumber();

        if (account.getBalance().compareTo(totalDue) < 0) {
            failureService.recordFailure(
                    borrowerId, account.getId(), null, TransactionType.EMI_PAYMENT,
                    totalDue, desc, "Insufficient balance for EMI payment"
            );
            throw new BadRequestException("Insufficient balance in account " + account.getAccountNumber()
                    + ". Required: ₹" + totalDue);
        }

        Instant now = Instant.now();
        account.setBalance(account.getBalance().subtract(totalDue));
        bankAccountRepository.save(account);

        Transaction txn = persistEmiTransaction(borrowerId, account, totalDue, "LOAN_EMI", desc, key);
        ledgerService.recordEmiRepayment(txn.getId(), account, principalPart, interestPart.add(penaltyPart), desc);

        target.setPaidAmount(totalDue);
        target.setStatus(EmiStatus.PAID);
        target.setPaidAt(now);
        emiScheduleRepository.save(target);

        BigDecimal nextOutstanding = loan.getOutstandingPrincipal().subtract(principalPart);
        if (nextOutstanding.compareTo(BigDecimal.ZERO) < 0) {
            nextOutstanding = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        loan.setOutstandingPrincipal(nextOutstanding);
        loan.setTotalPrincipalPaid(loan.getTotalPrincipalPaid().add(principalPart));
        loan.setTotalInterestPaid(loan.getTotalInterestPaid().add(interestPart));
        loan.setTotalPenaltyPaid(loan.getTotalPenaltyPaid().add(penaltyPart));

        boolean fullyPaid = unpaid.size() == 1 || nextOutstanding.compareTo(BigDecimal.ZERO) == 0;
        if (fullyPaid) {
            closeLoanAndApplication(loan, "NORMAL", now, borrowerId, loan.getUser().getEmail(),
                    "Final EMI #" + target.getInstallmentNumber() + " completed full loan repayment.");
        } else {
            loan.setNextDueDate(unpaid.get(1).getDueDate());
            loanRepository.save(loan);
        }

        LoanPayment payment = new LoanPayment();
        payment.setPaymentReference(generatePaymentRef());
        payment.setIdempotencyKey(key);
        payment.setLoan(loan);
        payment.setEmiSchedule(target);
        payment.setUser(loan.getUser());
        payment.setBankAccount(account);
        payment.setTransaction(txn);
        payment.setPaymentMode(mode);
        payment.setPrincipalPaid(principalPart);
        payment.setInterestPaid(interestPart);
        payment.setPenaltyPaid(penaltyPart);
        payment.setTotalPaid(totalDue);
        payment.setPaidAt(now);
        LoanPayment savedPayment = loanPaymentRepository.save(payment);

        notificationService.createNotification(
                borrowerId,
                fullyPaid ? "Loan Fully Repaid & Closed" : "EMI Payment Successful",
                "Paid ₹" + totalDue + " for " + loan.getLoanNumber() + " (EMI #" + target.getInstallmentNumber()
                        + ", Ref: " + savedPayment.getPaymentReference() + ").",
                "LOAN"
        );
        auditService.record(
                borrowerId, loan.getUser().getEmail(), "LOAN_EMI_PAYMENT", "LOAN_PAYMENT",
                savedPayment.getId().toString(), AuditOutcome.SUCCESS,
                desc + " paid ₹" + totalDue + (fullyPaid ? " [Loan CLOSED]" : ""), null
        );

        return LoanPaymentResponse.from(savedPayment, false);
    }

    @Transactional
    public LoanPaymentResponse executeEarlyClosure(
            UUID userId,
            UUID loanId,
            EarlyCloseRequest request,
            String idempotencyKey
    ) {
        String key = normalizeKey(idempotencyKey);
        if (key != null) {
            Optional<LoanPaymentResponse> replay = findIdempotentPaymentReplay(userId, key);
            if (replay.isPresent()) {
                return replay.get();
            }
        }

        Loan loan = loanRepository.findByIdForUpdate(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found"));
        if (!loan.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Loan not found");
        }
        if (loan.getStatus() != LoanStatus.ACTIVE) {
            throw new BadRequestException("Only ACTIVE loans can be closed early.");
        }

        BankAccount account = bankAccountRepository.findByIdForUpdate(request.accountId())
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
        if (!account.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Bank account not found");
        }
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Selected bank account must be ACTIVE.");
        }

        List<EmiSchedule> unpaid = emiScheduleRepository.findUnpaidByLoanIdForUpdate(loanId);
        EarlyClosureQuoteResponse quote = computeEarlyClosureQuote(loan, unpaid);
        BigDecimal totalPayable = quote.totalPayable();
        BigDecimal interestAndFee = quote.dueInterest().add(quote.preclosureFee());

        String desc = "Early loan closure settlement for " + loan.getLoanNumber();
        if (account.getBalance().compareTo(totalPayable) < 0) {
            failureService.recordFailure(
                    userId, account.getId(), null, TransactionType.EMI_PAYMENT,
                    totalPayable, desc, "Insufficient balance for early loan closure"
            );
            throw new BadRequestException("Insufficient balance for early closure. Required: ₹" + totalPayable);
        }

        Instant now = Instant.now();
        account.setBalance(account.getBalance().subtract(totalPayable));
        bankAccountRepository.save(account);

        Transaction txn = persistEmiTransaction(userId, account, totalPayable, "LOAN_CLOSURE", desc, key);
        ledgerService.recordEmiRepayment(
                txn.getId(), account, quote.outstandingPrincipal(),
                interestAndFee.add(quote.unpaidPenalties()), desc
        );

        for (int i = 0; i < unpaid.size(); i++) {
            EmiSchedule item = unpaid.get(i);
            item.setStatus(EmiStatus.PAID);
            item.setPaidAt(now);
            item.setPaidAmount(i == 0 ? totalPayable : BigDecimal.ZERO.setScale(2));
        }
        emiScheduleRepository.saveAll(unpaid);

        loan.setTotalPrincipalPaid(loan.getTotalPrincipalPaid().add(quote.outstandingPrincipal()));
        loan.setTotalInterestPaid(loan.getTotalInterestPaid().add(interestAndFee));
        loan.setTotalPenaltyPaid(loan.getTotalPenaltyPaid().add(quote.unpaidPenalties()));
        loan.setOutstandingPrincipal(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));

        closeLoanAndApplication(loan, "EARLY_CLOSURE", now, userId, loan.getUser().getEmail(),
                "Early closure completed via payment ₹" + totalPayable + " (Future interest saved: ₹" + quote.futureInterestSaved() + ")");

        LoanPayment payment = new LoanPayment();
        payment.setPaymentReference(generatePaymentRef());
        payment.setIdempotencyKey(key);
        payment.setLoan(loan);
        payment.setEmiSchedule(unpaid.isEmpty() ? null : unpaid.get(0));
        payment.setUser(loan.getUser());
        payment.setBankAccount(account);
        payment.setTransaction(txn);
        payment.setPaymentMode(LoanPaymentMode.EARLY_CLOSURE);
        payment.setPrincipalPaid(quote.outstandingPrincipal());
        payment.setInterestPaid(interestAndFee);
        payment.setPenaltyPaid(quote.unpaidPenalties());
        payment.setTotalPaid(totalPayable);
        payment.setPaidAt(now);
        LoanPayment savedPayment = loanPaymentRepository.save(payment);

        notificationService.createNotification(
                userId,
                "Loan Closed Early",
                "Loan " + loan.getLoanNumber() + " has been settled and CLOSED for ₹" + totalPayable
                        + ". Future interest saved: ₹" + quote.futureInterestSaved() + ".",
                "LOAN"
        );
        notificationService.sendEmailSafely(
                loan.getUser().getEmail(),
                "Finova Loan Closure Confirmation - " + loan.getLoanNumber(),
                "Your loan " + loan.getLoanNumber() + " has been closed early. Total paid: ₹" + totalPayable
        );
        auditService.record(
                userId, loan.getUser().getEmail(), "LOAN_EARLY_CLOSURE", "LOAN",
                loan.getId().toString(), AuditOutcome.SUCCESS,
                desc + " paid ₹" + totalPayable, null
        );

        return LoanPaymentResponse.from(savedPayment, false);
    }

    private EarlyClosureQuoteResponse computeEarlyClosureQuote(Loan loan, List<EmiSchedule> unpaid) {
        BigDecimal outstanding = loan.getOutstandingPrincipal().setScale(2, RoundingMode.HALF_UP);
        BigDecimal dueInterest = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalScheduledInterest = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal unpaidPenalties = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (EmiSchedule s : unpaid) {
            totalScheduledInterest = totalScheduledInterest.add(s.getInterestComponent());
            unpaidPenalties = unpaidPenalties.add(s.getPenaltyAmount());
            if (s.getStatus() == EmiStatus.DUE || s.getStatus() == EmiStatus.OVERDUE) {
                dueInterest = dueInterest.add(s.getInterestComponent());
            }
        }

        BigDecimal feePercent = emiProperties.getEarlyClosureFeePercent() != null
                ? emiProperties.getEarlyClosureFeePercent()
                : BigDecimal.ZERO;
        BigDecimal preclosureFee = outstanding.multiply(feePercent)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        BigDecimal totalPayable = outstanding.add(dueInterest).add(unpaidPenalties).add(preclosureFee)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal futureInterestSaved = totalScheduledInterest.subtract(dueInterest).max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        return new EarlyClosureQuoteResponse(
                loan.getId(),
                loan.getLoanNumber(),
                outstanding,
                dueInterest.setScale(2, RoundingMode.HALF_UP),
                unpaidPenalties.setScale(2, RoundingMode.HALF_UP),
                preclosureFee,
                totalPayable,
                futureInterestSaved,
                unpaid.size()
        );
    }

    private void closeLoanAndApplication(
            Loan loan,
            String closureType,
            Instant now,
            UUID actorId,
            String actorEmail,
            String notes
    ) {
        loan.setStatus(LoanStatus.CLOSED);
        loan.setClosedAt(now);
        loan.setClosureType(closureType);
        loan.setNextDueDate(null);
        loanRepository.save(loan);

        LoanApplication app = loan.getApplication();
        LoanApplicationStatus prev = app.getStatus();
        app.setStatus(LoanApplicationStatus.CLOSED);
        applicationRepository.save(app);

        LoanApplicationStatusHistory h = new LoanApplicationStatusHistory();
        h.setLoanApplicationId(app.getId());
        h.setFromStatus(prev);
        h.setToStatus(LoanApplicationStatus.CLOSED);
        h.setChangedByUserId(actorId);
        h.setChangedByEmail(actorEmail);
        h.setNotes(notes);
        statusHistoryRepository.save(h);
    }

    private Transaction persistEmiTransaction(
            UUID borrowerId,
            BankAccount account,
            BigDecimal amount,
            String category,
            String description,
            String idempotencyKey
    ) {
        Instant now = Instant.now();
        Transaction txn = new Transaction();
        txn.setReferenceNumber("TXN-" + REF_DATE_FMT.format(now) + "-" + (10000000L + RANDOM.nextInt(90000000)));
        txn.setIdempotencyKey(idempotencyKey != null ? "EMI-" + idempotencyKey : null);
        txn.setInitiatedByUserId(borrowerId);
        txn.setSourceAccount(account);
        txn.setDestinationAccount(null);
        txn.setTransactionType(TransactionType.EMI_PAYMENT);
        txn.setStatus(TransactionStatus.SUCCESS);
        txn.setAmount(amount);
        txn.setCurrency("INR");
        txn.setCategory(category);
        txn.setDescription(description);
        txn.setCompletedAt(now);
        return transactionRepository.save(txn);
    }

    private String normalizeKey(String key) {
        return (key == null || key.isBlank()) ? null : key.trim();
    }

    private String generatePaymentRef() {
        return "PAY-" + REF_DATE_FMT.format(Instant.now()) + "-" + (100000 + RANDOM.nextInt(900000));
    }
}

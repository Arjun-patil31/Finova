package com.finova.loan;

import com.finova.account.AccountStatus;
import com.finova.account.BankAccount;
import com.finova.account.BankAccountRepository;
import com.finova.audit.AuditOutcome;
import com.finova.audit.AuditService;
import com.finova.common.EmiCalculatorUtils;
import com.finova.emi.EmiSchedule;
import com.finova.emi.EmiScheduleRepository;
import com.finova.emi.EmiStatus;
import com.finova.emi.dto.LoanResponse;
import com.finova.exception.BadRequestException;
import com.finova.exception.ConflictException;
import com.finova.exception.ResourceNotFoundException;
import com.finova.ledger.LedgerService;
import com.finova.notification.NotificationService;
import com.finova.transaction.Transaction;
import com.finova.transaction.TransactionRepository;
import com.finova.transaction.TransactionStatus;
import com.finova.transaction.TransactionType;
import com.finova.user.KycStatus;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoanDisbursementService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter REF_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final LoanApplicationRepository applicationRepository;
    private final LoanApplicationStatusHistoryRepository statusHistoryRepository;
    private final LoanRepository loanRepository;
    private final EmiScheduleRepository emiScheduleRepository;
    private final BankAccountRepository bankAccountRepository;
    private final TransactionRepository transactionRepository;
    private final LedgerService ledgerService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public LoanDisbursementService(
            LoanApplicationRepository applicationRepository,
            LoanApplicationStatusHistoryRepository statusHistoryRepository,
            LoanRepository loanRepository,
            EmiScheduleRepository emiScheduleRepository,
            BankAccountRepository bankAccountRepository,
            TransactionRepository transactionRepository,
            LedgerService ledgerService,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.applicationRepository = applicationRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.loanRepository = loanRepository;
        this.emiScheduleRepository = emiScheduleRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.transactionRepository = transactionRepository;
        this.ledgerService = ledgerService;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
    @Transactional
    public LoanResponse disburseLoan(UUID applicationId, UUID actorUserId, String actorEmail, UUID overrideAccountId) {
        return disburseInternal(applicationId, actorUserId, actorEmail, overrideAccountId, LocalDate.now(ZoneOffset.UTC));
    }

    @Transactional
    public LoanResponse disburseLoanWithAnchorDate(
            UUID applicationId, UUID actorUserId, String actorEmail, UUID overrideAccountId, LocalDate disbursementDate
    ) {
        return disburseInternal(applicationId, actorUserId, actorEmail, overrideAccountId, disbursementDate);
    }

    private LoanResponse disburseInternal(
            UUID applicationId,
            UUID actorUserId,
            String actorEmail,
            UUID overrideAccountId,
            LocalDate disbursementDate
    ) {
        LoanApplication lockedApp = applicationRepository.findByIdForUpdate(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));

        if (loanRepository.existsByApplicationId(applicationId)) {
            throw new ConflictException("This loan application has already been disbursed.");
        }
        if (lockedApp.getStatus() != LoanApplicationStatus.APPROVED) {
            throw new BadRequestException("Only APPROVED applications can be disbursed. Current status: " + lockedApp.getStatus());
        }

        LoanApplication app = applicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));

        if (app.getUser().getKycStatus() != KycStatus.VERIFIED) {
            throw new BadRequestException("Applicant KYC must be VERIFIED prior to disbursement.");
        }

        UUID targetAccountId = resolveDisbursementAccountId(app, overrideAccountId);
        BankAccount account = bankAccountRepository.findByIdForUpdate(targetAccountId)
                .orElseThrow(() -> new ResourceNotFoundException("Disbursement bank account not found"));

        if (!account.getUser().getId().equals(app.getUser().getId())) {
            throw new BadRequestException("Disbursement account must belong to the loan applicant.");
        }
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Disbursement account must be ACTIVE. Current status: " + account.getStatus());
        }

        BigDecimal principal = app.getRequestedAmount();
        Instant now = Instant.now();

        account.setBalance(account.getBalance().add(principal));
        bankAccountRepository.save(account);

        String desc = "Loan disbursement for " + app.getAgreedLoanName() + " (" + app.getApplicationNumber() + ")";
        Transaction txn = new Transaction();
        txn.setReferenceNumber(generateTxnRef());
        txn.setInitiatedByUserId(actorUserId);
        txn.setSourceAccount(null);
        txn.setDestinationAccount(account);
        txn.setTransactionType(TransactionType.LOAN_DISBURSEMENT);
        txn.setStatus(TransactionStatus.SUCCESS);
        txn.setAmount(principal);
        txn.setCurrency("INR");
        txn.setCategory("LOAN_DISBURSEMENT");
        txn.setDescription(desc);
        txn.setCompletedAt(now);
        Transaction savedTxn = transactionRepository.save(txn);

        ledgerService.recordLoanDisbursement(savedTxn.getId(), account, principal, desc);

        LocalDate firstDueDate = (disbursementDate != null ? disbursementDate : LocalDate.now(ZoneOffset.UTC)).plusMonths(1);
        EmiCalculatorUtils.AmortizationPlan plan = EmiCalculatorUtils.generateSchedule(
                principal, app.getAgreedInterestRate(), app.getTenureMonths(), firstDueDate
        );

        Loan loan = new Loan();
        loan.setLoanNumber(generateLoanNumber());
        loan.setApplication(app);
        loan.setUser(app.getUser());
        loan.setLoanType(app.getLoanType());
        loan.setDisbursementAccount(account);
        loan.setRepaymentAccount(account);
        loan.setLoanName(app.getAgreedLoanName());
        loan.setPrincipalAmount(principal);
        loan.setAnnualInterestRate(app.getAgreedInterestRate());
        loan.setTenureMonths(app.getTenureMonths());
        loan.setMonthlyEmi(plan.monthlyEmi());
        loan.setTotalInterestPayable(plan.totalInterestPayable());
        loan.setTotalPayable(plan.totalPayable());
        loan.setOutstandingPrincipal(principal);
        loan.setStatus(LoanStatus.ACTIVE);
        loan.setDisbursedByUserId(actorUserId);
        loan.setDisbursementTransactionId(savedTxn.getId());
        loan.setDisbursedAt(now);
        loan.setNextDueDate(firstDueDate);
        Loan savedLoan = loanRepository.save(loan);

        List<EmiSchedule> schedules = new ArrayList<>(plan.schedule().size());
        for (EmiCalculatorUtils.ScheduleLine line : plan.schedule()) {
            EmiSchedule s = new EmiSchedule();
            s.setLoan(savedLoan);
            s.setInstallmentNumber(line.installmentNumber());
            s.setDueDate(line.dueDate());
            s.setOpeningPrincipal(line.openingPrincipal());
            s.setEmiAmount(line.emiAmount());
            s.setPrincipalComponent(line.principalComponent());
            s.setInterestComponent(line.interestComponent());
            s.setClosingPrincipal(line.closingPrincipal());
            s.setStatus(EmiStatus.UPCOMING);
            schedules.add(s);
        }
        emiScheduleRepository.saveAll(schedules);

        app.setDisbursementAccount(account);
        app.setDisbursedAt(now);
        app.setStatus(LoanApplicationStatus.ACTIVE);
        applicationRepository.save(app);

        recordHistory(app.getId(), LoanApplicationStatus.APPROVED, LoanApplicationStatus.DISBURSED,
                actorUserId, actorEmail, "Disbursed ₹" + principal + " to account " + account.getAccountNumber() + " (Txn: " + savedTxn.getReferenceNumber() + ")");
        recordHistory(app.getId(), LoanApplicationStatus.DISBURSED, LoanApplicationStatus.ACTIVE,
                actorUserId, actorEmail, "Loan " + savedLoan.getLoanNumber() + " activated with " + app.getTenureMonths() + " monthly EMI installments");

        notificationService.createNotification(
                app.getUser().getId(),
                "Loan Disbursed to Your Account",
                "₹" + principal + " for " + savedLoan.getLoanName() + " (" + savedLoan.getLoanNumber() + ") has been credited to " + account.getAccountNumber() + ".",
                "LOAN"
        );
        notificationService.sendEmailSafely(
                app.getUser().getEmail(),
                "Finova Loan Disbursed - " + savedLoan.getLoanNumber(),
                "Your loan " + savedLoan.getLoanNumber() + " for ₹" + principal + " has been disbursed. Monthly EMI: ₹" + savedLoan.getMonthlyEmi()
        );
        auditService.record(
                actorUserId, actorEmail, "LOAN_DISBURSE", "LOAN",
                savedLoan.getId().toString(), AuditOutcome.SUCCESS,
                "Disbursed loan " + savedLoan.getLoanNumber() + " (" + app.getApplicationNumber() + ") for ₹" + principal + " to " + account.getAccountNumber(),
                null
        );

        return LoanResponse.from(savedLoan);
    }

    private UUID resolveDisbursementAccountId(LoanApplication app, UUID overrideAccountId) {
        if (overrideAccountId != null) {
            return overrideAccountId;
        }
        if (app.getDisbursementAccount() != null) {
            return app.getDisbursementAccount().getId();
        }
        return bankAccountRepository.findByUserIdOrderByCreatedAtDesc(app.getUser().getId()).stream()
                .filter(a -> a.getStatus() == AccountStatus.ACTIVE)
                .map(BankAccount::getId)
                .findFirst()
                .orElseThrow(() -> new BadRequestException("Applicant does not have an ACTIVE bank account for loan disbursement."));
    }

    private void recordHistory(
            UUID applicationId, LoanApplicationStatus from, LoanApplicationStatus to, UUID actorId, String actorEmail, String notes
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

    private String generateLoanNumber() {
        return "FNL-" + REF_DATE_FMT.format(Instant.now()) + "-" + (100000 + RANDOM.nextInt(900000));
    }

    private String generateTxnRef() {
        return "TXN-" + REF_DATE_FMT.format(Instant.now()) + "-" + (10000000L + RANDOM.nextInt(90000000));
    }
}

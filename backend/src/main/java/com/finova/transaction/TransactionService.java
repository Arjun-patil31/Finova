package com.finova.transaction;

import com.finova.account.AccountStatus;
import com.finova.account.AccountType;
import com.finova.account.BankAccount;
import com.finova.account.BankAccountRepository;
import com.finova.account.dto.BankAccountResponse;
import com.finova.audit.AuditOutcome;
import com.finova.audit.AuditService;
import com.finova.beneficiary.Beneficiary;
import com.finova.beneficiary.BeneficiaryRepository;
import com.finova.common.TokenUtils;
import com.finova.emi.EmiSchedule;
import com.finova.emi.EmiScheduleRepository;
import com.finova.emi.dto.LoanResponse;
import com.finova.exception.BadRequestException;
import com.finova.exception.ConflictException;
import com.finova.exception.ResourceNotFoundException;
import com.finova.fraud.FraudDetectionService;
import com.finova.ledger.LedgerService;
import com.finova.loan.Loan;
import com.finova.loan.LoanRepository;
import com.finova.loan.LoanStatus;
import com.finova.notification.NotificationService;
import com.finova.transaction.dto.DashboardSummaryResponse;
import com.finova.transaction.dto.DepositWithdrawRequest;
import com.finova.transaction.dto.TransactionResponse;
import com.finova.transaction.dto.TransferRequest;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter REF_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter MONTH_LABEL_FMT = DateTimeFormatter.ofPattern("MMM");

    private final TransactionRepository transactionRepository;
    private final BankAccountRepository bankAccountRepository;
    private final BeneficiaryRepository beneficiaryRepository;
    private final LedgerService ledgerService;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final TransactionFailureService failureService;
    private final LoanRepository loanRepository;
    private final EmiScheduleRepository emiScheduleRepository;
    private final FraudDetectionService fraudDetectionService;
    private final BigDecimal maxDemoDepositAmount;
    private final BigDecimal maxDemoWithdrawalAmount;

    public TransactionService(
            TransactionRepository transactionRepository,
            BankAccountRepository bankAccountRepository,
            BeneficiaryRepository beneficiaryRepository,
            LedgerService ledgerService,
            NotificationService notificationService,
            AuditService auditService,
            TransactionFailureService failureService,
            LoanRepository loanRepository,
            EmiScheduleRepository emiScheduleRepository,
            FraudDetectionService fraudDetectionService,
            @Value("${finova.banking.max-demo-deposit-amount:100000.00}") BigDecimal maxDemoDepositAmount,
            @Value("${finova.banking.max-demo-withdrawal-amount:100000.00}") BigDecimal maxDemoWithdrawalAmount
    ) {
        this.transactionRepository = transactionRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.beneficiaryRepository = beneficiaryRepository;
        this.ledgerService = ledgerService;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.failureService = failureService;
        this.loanRepository = loanRepository;
        this.emiScheduleRepository = emiScheduleRepository;
        this.fraudDetectionService = fraudDetectionService;
        this.maxDemoDepositAmount = maxDemoDepositAmount;
        this.maxDemoWithdrawalAmount = maxDemoWithdrawalAmount;
    }

    @Transactional(readOnly = true)
    public Optional<TransactionResponse> findIdempotentReplay(UUID userId, String idempotencyKey, String expectedPayloadHash) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return Optional.empty();
        }
        Optional<Transaction> existing = transactionRepository.findByInitiatedByUserIdAndIdempotencyKey(
                userId, idempotencyKey.trim());
        if (existing.isPresent()) {
            Transaction txn = existing.get();
            if (txn.getIdempotencyPayloadHash() != null
                    && expectedPayloadHash != null
                    && !txn.getIdempotencyPayloadHash().equals(expectedPayloadHash)) {
                throw new ConflictException("Idempotency-Key was already used with a different request payload.");
            }
            return Optional.of(TransactionResponse.from(txn, userId, true));
        }
        return Optional.empty();
    }

    @Transactional
    public TransactionResponse executeDeposit(UUID userId, DepositWithdrawRequest request, String idempotencyKey) {
        BigDecimal amount = validatePositiveAmount(request.amount());
        if (amount.compareTo(maxDemoDepositAmount) > 0) {
            throw new BadRequestException("Demo deposit cannot exceed maximum limit of " + maxDemoDepositAmount);
        }

        String key = normalizeKey(idempotencyKey);
        String payloadHash = computePayloadHash("DEPOSIT", null, request.accountId().toString(), amount);
        Optional<TransactionResponse> replay = findIdempotentReplay(userId, key, payloadHash);
        if (replay.isPresent()) {
            return replay.get();
        }

        BankAccount target = bankAccountRepository.findByIdForUpdate(request.accountId())
                .filter(a -> a.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));

        if (target.getStatus() != AccountStatus.ACTIVE) {
            String reason = "Deposits are only allowed on ACTIVE accounts. Current status: " + target.getStatus();
            failureService.recordFailure(userId, null, target.getId(), TransactionType.DEPOSIT, amount, request.description(), reason);
            throw new BadRequestException(reason);
        }

        target.setBalance(target.getBalance().add(amount));
        bankAccountRepository.save(target);

        String desc = (request.description() != null && !request.description().isBlank())
                ? request.description().trim()
                : "Simulated demo deposit to " + target.getAccountNumber();
        String category = normalizeCategory(request.category(), "DEPOSIT");

        Transaction txn = persistSuccessTransaction(
                userId, null, target, TransactionType.DEPOSIT, amount, category, desc, key, payloadHash
        );
        ledgerService.recordCustomerDeposit(txn.getId(), target, amount, desc);

        notificationService.createNotification(
                userId,
                "Demo Deposit Credited",
                "₹" + amount + " credited to account " + target.getAccountNumber() + " (Ref: " + txn.getReferenceNumber() + ").",
                "TRANSACTION"
        );
        auditService.record(
                userId, target.getUser().getEmail(), "TRANSACTION_DEPOSIT", "TRANSACTION",
                txn.getId().toString(), AuditOutcome.SUCCESS,
                "Deposited " + amount + " to " + target.getAccountNumber(), null
        );

        return TransactionResponse.from(txn, userId, false);
    }

    @Transactional
    public TransactionResponse executeWithdrawal(UUID userId, DepositWithdrawRequest request, String idempotencyKey) {
        BigDecimal amount = validatePositiveAmount(request.amount());
        if (amount.compareTo(maxDemoWithdrawalAmount) > 0) {
            throw new BadRequestException("Demo withdrawal cannot exceed maximum limit of " + maxDemoWithdrawalAmount);
        }

        String key = normalizeKey(idempotencyKey);
        String payloadHash = computePayloadHash("WITHDRAWAL", request.accountId().toString(), null, amount);
        Optional<TransactionResponse> replay = findIdempotentReplay(userId, key, payloadHash);
        if (replay.isPresent()) {
            return replay.get();
        }

        BankAccount source = bankAccountRepository.findByIdForUpdate(request.accountId())
                .filter(a -> a.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));

        if (source.getStatus() != AccountStatus.ACTIVE) {
            String reason = "Withdrawals are only allowed from ACTIVE accounts. Current status: " + source.getStatus();
            Transaction failed = failureService.recordFailure(userId, source.getId(), null, TransactionType.WITHDRAWAL, amount, request.description(), reason);
            fraudDetectionService.recordFailedTransactionAndCheck(userId, failed != null ? failed.getId() : null, false);
            throw new BadRequestException(reason);
        }
        if (source.getBalance().compareTo(amount) < 0) {
            String reason = "Insufficient balance for withdrawal.";
            Transaction failed = failureService.recordFailure(userId, source.getId(), null, TransactionType.WITHDRAWAL, amount, request.description(), reason);
            fraudDetectionService.recordFailedTransactionAndCheck(userId, failed != null ? failed.getId() : null, false);
            throw new BadRequestException(reason);
        }
        checkDailyLimitOrFail(userId, source, null, TransactionType.WITHDRAWAL, amount, request.description());

        source.setBalance(source.getBalance().subtract(amount));
        bankAccountRepository.save(source);

        String desc = (request.description() != null && !request.description().isBlank())
                ? request.description().trim()
                : "Simulated demo withdrawal from " + source.getAccountNumber();
        String category = normalizeCategory(request.category(), "WITHDRAWAL");

        Transaction txn = persistSuccessTransaction(
                userId, source, null, TransactionType.WITHDRAWAL, amount, category, desc, key, payloadHash
        );
        ledgerService.recordCustomerWithdrawal(txn.getId(), source, amount, desc);
        fraudDetectionService.evaluateSuccessfulTransaction(userId, txn);

        notificationService.createNotification(
                userId,
                "Demo Withdrawal Processed",
                "₹" + amount + " withdrawn from account " + source.getAccountNumber() + " (Ref: " + txn.getReferenceNumber() + ").",
                "TRANSACTION"
        );
        auditService.record(
                userId, source.getUser().getEmail(), "TRANSACTION_WITHDRAWAL", "TRANSACTION",
                txn.getId().toString(), AuditOutcome.SUCCESS,
                "Withdrew " + amount + " from " + source.getAccountNumber(), null
        );

        return TransactionResponse.from(txn, userId, false);
    }

    @Transactional
    public TransactionResponse executeTransfer(UUID userId, TransferRequest request, String idempotencyKey) {
        BigDecimal amount = validatePositiveAmount(request.amount());
        String targetAccountNumber = resolveDestinationAccountNumber(userId, request);

        String key = normalizeKey(idempotencyKey);
        String payloadHash = computePayloadHash("TRANSFER", request.sourceAccountId().toString(), targetAccountNumber, amount);
        Optional<TransactionResponse> replay = findIdempotentReplay(userId, key, payloadHash);
        if (replay.isPresent()) {
            return replay.get();
        }

        UUID sourceId = bankAccountRepository.findAccountIdByIdAndUserId(request.sourceAccountId(), userId)
                .orElseThrow(() -> new ResourceNotFoundException("Source bank account not found"));
        UUID destId = bankAccountRepository.findAccountIdByAccountNumber(targetAccountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Destination bank account not found"));

        if (sourceId.equals(destId)) {
            throw new BadRequestException("Source and destination accounts cannot be the same.");
        }

        // Lock both accounts in deterministic ascending UUID order before loading entities into JPA persistence context
        LockedPair pair = lockInConsistentOrder(sourceId, destId);
        BankAccount source = pair.first();
        BankAccount destination = pair.second();

        if (!source.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Source bank account not found");
        }
        if (!source.getCurrency().equalsIgnoreCase(destination.getCurrency())) {
            String reason = "Currency mismatch between source and destination accounts.";
            failureService.recordFailure(userId, source.getId(), destination.getId(), TransactionType.TRANSFER, amount, request.description(), reason);
            throw new BadRequestException(reason);
        }
        if (source.getStatus() != AccountStatus.ACTIVE) {
            String reason = "Transfers are not allowed from a " + source.getStatus() + " account.";
            Transaction failed = failureService.recordFailure(userId, source.getId(), destination.getId(), TransactionType.TRANSFER, amount, request.description(), reason);
            fraudDetectionService.recordFailedTransactionAndCheck(userId, failed != null ? failed.getId() : null, false);
            throw new BadRequestException(reason);
        }
        if (destination.getStatus() != AccountStatus.ACTIVE) {
            String reason = "Destination account is " + destination.getStatus() + " and cannot receive funds.";
            Transaction failed = failureService.recordFailure(userId, source.getId(), destination.getId(), TransactionType.TRANSFER, amount, request.description(), reason);
            fraudDetectionService.recordFailedTransactionAndCheck(userId, failed != null ? failed.getId() : null, false);
            throw new BadRequestException(reason);
        }
        if (source.getBalance().compareTo(amount) < 0) {
            String reason = "Insufficient available balance for transfer.";
            Transaction failed = failureService.recordFailure(userId, source.getId(), destination.getId(), TransactionType.TRANSFER, amount, request.description(), reason);
            fraudDetectionService.recordFailedTransactionAndCheck(userId, failed != null ? failed.getId() : null, false);
            throw new BadRequestException(reason);
        }
        checkDailyLimitOrFail(userId, source, destination.getId(), TransactionType.TRANSFER, amount, request.description());

        source.setBalance(source.getBalance().subtract(amount));
        destination.setBalance(destination.getBalance().add(amount));
        bankAccountRepository.saveAll(List.of(source, destination));

        String desc = (request.description() != null && !request.description().isBlank())
                ? request.description().trim()
                : "Transfer to " + destination.getAccountNumber();
        String category = normalizeCategory(request.category(), "TRANSFER");

        Transaction txn = persistSuccessTransaction(
                userId, source, destination, TransactionType.TRANSFER, amount, category, desc, key, payloadHash
        );
        ledgerService.recordCustomerTransfer(txn.getId(), source, destination, amount, desc);
        fraudDetectionService.evaluateSuccessfulTransaction(userId, txn);

        notificationService.createNotification(
                userId,
                "Transfer Sent",
                "₹" + amount + " transferred from " + source.getAccountNumber() + " to " + destination.getAccountNumber() + ".",
                "TRANSACTION"
        );
        if (!destination.getUser().getId().equals(userId)) {
            notificationService.createNotification(
                    destination.getUser().getId(),
                    "Funds Received",
                    "₹" + amount + " credited to your account " + destination.getAccountNumber() + " (Ref: " + txn.getReferenceNumber() + ").",
                    "TRANSACTION"
            );
        }

        auditService.record(
                userId, source.getUser().getEmail(), "TRANSACTION_TRANSFER", "TRANSACTION",
                txn.getId().toString(), AuditOutcome.SUCCESS,
                "Transferred " + amount + " from " + source.getAccountNumber() + " to " + destination.getAccountNumber(), null
        );

        return TransactionResponse.from(txn, userId, false);
    }

    @Transactional(readOnly = true)
    public Page<TransactionResponse> searchCustomerTransactions(
            UUID userId,
            UUID accountId,
            TransactionType type,
            BigDecimal minAmount,
            BigDecimal maxAmount,
            Instant fromDate,
            Instant toDate,
            String search,
            Pageable pageable
    ) {
        List<BankAccount> ownedAccounts = bankAccountRepository.findByUserIdOrderByCreatedAtDesc(userId);
        Set<UUID> ownedIds = ownedAccounts.stream().map(BankAccount::getId).collect(Collectors.toSet());
        if (ownedIds.isEmpty()) {
            return Page.empty(pageable);
        }
        if (accountId != null && !ownedIds.contains(accountId)) {
            throw new ResourceNotFoundException("Bank account not found");
        }

        Specification<Transaction> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (accountId != null) {
                predicates.add(cb.or(
                        cb.equal(root.get("sourceAccount").get("id"), accountId),
                        cb.equal(root.get("destinationAccount").get("id"), accountId)
                ));
            } else {
                predicates.add(cb.or(
                        root.get("sourceAccount").get("id").in(ownedIds),
                        root.get("destinationAccount").get("id").in(ownedIds)
                ));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("transactionType"), type));
            }
            if (minAmount != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("amount"), minAmount));
            }
            if (maxAmount != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("amount"), maxAmount));
            }
            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), fromDate));
            }
            if (toDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), toDate));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("referenceNumber")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(root.get("category")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        return transactionRepository.findAll(spec, pageable)
                .map(t -> TransactionResponse.from(t, userId, false));
    }

    @Transactional(readOnly = true)
    public TransactionResponse getCustomerTransaction(UUID userId, UUID transactionId) {
        Transaction txn = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));

        boolean ownsSource = txn.getSourceAccount() != null
                && txn.getSourceAccount().getUser().getId().equals(userId);
        boolean ownsDest = txn.getDestinationAccount() != null
                && txn.getDestinationAccount().getUser().getId().equals(userId);

        if (!ownsSource && !ownsDest) {
            throw new ResourceNotFoundException("Transaction not found");
        }
        return TransactionResponse.from(txn, userId, false);
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getCustomerDashboardSummary(UUID userId) {
        List<BankAccount> accounts = bankAccountRepository.findByUserIdOrderByCreatedAtDesc(userId);
        BigDecimal totalBalance = accounts.stream()
                .filter(a -> a.getStatus() != AccountStatus.CLOSED)
                .map(BankAccount::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal savingsBalance = accounts.stream()
                .filter(a -> a.getStatus() != AccountStatus.CLOSED && a.getAccountType() == AccountType.SAVINGS)
                .map(BankAccount::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal currentBalance = accounts.stream()
                .filter(a -> a.getStatus() != AccountStatus.CLOSED && a.getAccountType() == AccountType.CURRENT)
                .map(BankAccount::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);

        int activeCount = (int) accounts.stream()
                .filter(a -> a.getStatus() == AccountStatus.ACTIVE)
                .count();

        List<Transaction> allTxns = transactionRepository.findAllForUser(userId);
        YearMonth currentMonth = YearMonth.now(ZoneOffset.UTC);

        BigDecimal totalIncoming = BigDecimal.ZERO;
        BigDecimal totalOutgoing = BigDecimal.ZERO;
        BigDecimal monthlyIncome = BigDecimal.ZERO;
        BigDecimal monthlyExpense = BigDecimal.ZERO;
        Map<String, BigDecimal> categoryTotals = new LinkedHashMap<>();

        Map<YearMonth, BigDecimal[]> monthBuckets = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            monthBuckets.put(currentMonth.minusMonths(i), new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }

        for (Transaction t : allTxns) {
            if (t.getStatus() != TransactionStatus.SUCCESS) {
                continue;
            }
            boolean ownsSource = t.getSourceAccount() != null
                    && t.getSourceAccount().getUser().getId().equals(userId);
            boolean ownsDest = t.getDestinationAccount() != null
                    && t.getDestinationAccount().getUser().getId().equals(userId);

            // Exclude self-account transfers from external income/expense totals
            if (ownsSource && ownsDest) {
                continue;
            }

            YearMonth ym = YearMonth.from(t.getCreatedAt().atZone(ZoneOffset.UTC));
            if (ownsDest) {
                totalIncoming = totalIncoming.add(t.getAmount());
                if (ym.equals(currentMonth)) {
                    monthlyIncome = monthlyIncome.add(t.getAmount());
                }
                if (monthBuckets.containsKey(ym)) {
                    monthBuckets.get(ym)[0] = monthBuckets.get(ym)[0].add(t.getAmount());
                }
            } else if (ownsSource) {
                totalOutgoing = totalOutgoing.add(t.getAmount());
                if (ym.equals(currentMonth)) {
                    monthlyExpense = monthlyExpense.add(t.getAmount());
                    categoryTotals.merge(t.getCategory(), t.getAmount(), BigDecimal::add);
                }
                if (monthBuckets.containsKey(ym)) {
                    monthBuckets.get(ym)[1] = monthBuckets.get(ym)[1].add(t.getAmount());
                }
            }
        }

        List<DashboardSummaryResponse.MonthlyFlowPoint> monthlyChart = monthBuckets.entrySet().stream()
                .map(e -> new DashboardSummaryResponse.MonthlyFlowPoint(
                        e.getKey().format(MONTH_LABEL_FMT),
                        e.getValue()[0].setScale(2, RoundingMode.HALF_UP),
                        e.getValue()[1].setScale(2, RoundingMode.HALF_UP)
                ))
                .toList();

        List<DashboardSummaryResponse.CategorySpendPoint> categoryBreakdown = categoryTotals.entrySet().stream()
                .map(e -> new DashboardSummaryResponse.CategorySpendPoint(
                        e.getKey(),
                        e.getValue().setScale(2, RoundingMode.HALF_UP)
                ))
                .toList();

        List<TransactionResponse> recent = allTxns.stream()
                .limit(6)
                .map(t -> TransactionResponse.from(t, userId, false))
                .toList();

        List<LoanResponse> activeLoans = loanRepository.findByUserIdWithDetails(userId).stream()
                .filter(l -> l.getStatus() == LoanStatus.ACTIVE)
                .map(LoanResponse::from)
                .toList();
        BigDecimal outstandingLoanAmount = loanRepository.sumActiveOutstandingByUser(userId)
                .setScale(2, RoundingMode.HALF_UP);
        List<EmiSchedule> upcomingEmis = emiScheduleRepository.findNextUnpaidForUser(userId);
        BigDecimal upcomingEmiAmount = upcomingEmis.isEmpty()
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : upcomingEmis.get(0).getEmiAmount().add(upcomingEmis.get(0).getPenaltyAmount())
                        .subtract(upcomingEmis.get(0).getPaidAmount()).setScale(2, RoundingMode.HALF_UP);
        LocalDate upcomingEmiDueDate = upcomingEmis.isEmpty() ? null : upcomingEmis.get(0).getDueDate();
        long overdueEmiCount = emiScheduleRepository.countOverdueByUser(userId);

        return new DashboardSummaryResponse(
                totalBalance,
                savingsBalance,
                currentBalance,
                totalIncoming.setScale(2, RoundingMode.HALF_UP),
                totalOutgoing.setScale(2, RoundingMode.HALF_UP),
                monthlyIncome.setScale(2, RoundingMode.HALF_UP),
                monthlyExpense.setScale(2, RoundingMode.HALF_UP),
                activeCount,
                activeLoans.size(),
                outstandingLoanAmount,
                upcomingEmiAmount,
                upcomingEmiDueDate,
                overdueEmiCount,
                activeLoans,
                accounts.stream().map(BankAccountResponse::from).toList(),
                recent,
                monthlyChart,
                categoryBreakdown
        );
    }

    public String buildDepositPayloadHash(UUID accountId, BigDecimal amount) {
        return computePayloadHash("DEPOSIT", null, accountId.toString(), validatePositiveAmount(amount));
    }

    public String buildWithdrawalPayloadHash(UUID accountId, BigDecimal amount) {
        return computePayloadHash("WITHDRAWAL", accountId.toString(), null, validatePositiveAmount(amount));
    }

    public String buildTransferPayloadHash(UUID userId, TransferRequest request) {
        String target = resolveDestinationAccountNumber(userId, request);
        return computePayloadHash("TRANSFER", request.sourceAccountId().toString(), target, validatePositiveAmount(request.amount()));
    }

    private String resolveDestinationAccountNumber(UUID userId, TransferRequest request) {
        if (request.beneficiaryId() != null) {
            Beneficiary beneficiary = beneficiaryRepository.findByIdAndOwnerUserId(request.beneficiaryId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Beneficiary not found"));
            return beneficiary.getAccountNumber();
        }
        if (request.destinationAccountNumber() != null && !request.destinationAccountNumber().isBlank()) {
            return request.destinationAccountNumber().trim();
        }
        throw new BadRequestException("Either destinationAccountNumber or beneficiaryId must be provided.");
    }

    private void checkDailyLimitOrFail(
            UUID userId,
            BankAccount source,
            UUID destinationId,
            TransactionType type,
            BigDecimal incomingAmount,
            String description
    ) {
        Instant dayStart = LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant();
        BigDecimal usedToday = transactionRepository.sumDailyOutgoingByAccount(source.getId(), dayStart);
        if (usedToday.add(incomingAmount).compareTo(source.getDailyTransferLimit()) > 0) {
            String reason = "Daily transfer/withdrawal limit exceeded. Limit: " + source.getDailyTransferLimit()
                    + ", Used today: " + usedToday;
            Transaction failed = failureService.recordFailure(userId, source.getId(), destinationId, type, incomingAmount, description, reason);
            fraudDetectionService.recordFailedTransactionAndCheck(userId, failed != null ? failed.getId() : null, true);
            throw new BadRequestException(reason);
        }
    }

    private LockedPair lockInConsistentOrder(UUID firstRoleId, UUID secondRoleId) {
        UUID minId = firstRoleId.compareTo(secondRoleId) <= 0 ? firstRoleId : secondRoleId;
        UUID maxId = minId.equals(firstRoleId) ? secondRoleId : firstRoleId;

        BankAccount minAcct = bankAccountRepository.findByIdForUpdate(minId)
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
        BankAccount maxAcct = bankAccountRepository.findByIdForUpdate(maxId)
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));

        return firstRoleId.equals(minId)
                ? new LockedPair(minAcct, maxAcct)
                : new LockedPair(maxAcct, minAcct);
    }

    private Transaction persistSuccessTransaction(
            UUID userId,
            BankAccount source,
            BankAccount destination,
            TransactionType type,
            BigDecimal amount,
            String category,
            String description,
            String idempotencyKey,
            String payloadHash
    ) {
        Instant now = Instant.now();
        Transaction txn = new Transaction();
        txn.setReferenceNumber(generateReferenceNumber());
        txn.setIdempotencyKey(idempotencyKey);
        txn.setIdempotencyPayloadHash(payloadHash);
        txn.setInitiatedByUserId(userId);
        txn.setSourceAccount(source);
        txn.setDestinationAccount(destination);
        txn.setTransactionType(type);
        txn.setStatus(TransactionStatus.SUCCESS);
        txn.setAmount(amount);
        txn.setCurrency("INR");
        txn.setCategory(category);
        txn.setDescription(description);
        txn.setCompletedAt(now);
        return transactionRepository.save(txn);
    }

    private String computePayloadHash(String op, String src, String dst, BigDecimal amount) {
        String canonical = op + "|" + (src == null ? "" : src) + "|" + (dst == null ? "" : dst)
                + "|" + amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
        return TokenUtils.sha256Hex(canonical);
    }

    private BigDecimal validatePositiveAmount(BigDecimal raw) {
        if (raw == null || raw.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Transaction amount must be greater than zero.");
        }
        return raw.setScale(2, RoundingMode.HALF_UP);
    }

    private String normalizeKey(String key) {
        return (key == null || key.isBlank()) ? null : key.trim();
    }

    private String normalizeCategory(String category, String fallback) {
        return (category == null || category.isBlank()) ? fallback : category.trim().toUpperCase();
    }

    private String generateReferenceNumber() {
        String datePart = REF_DATE_FMT.format(Instant.now());
        String randomPart = Long.toString(10000000L + RANDOM.nextInt(90000000));
        return "TXN-" + datePart + "-" + randomPart;
    }

    private record LockedPair(BankAccount first, BankAccount second) {
    }
}

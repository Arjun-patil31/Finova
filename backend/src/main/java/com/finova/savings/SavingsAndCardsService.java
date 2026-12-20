package com.finova.savings;

import com.finova.account.AccountStatus;
import com.finova.account.BankAccount;
import com.finova.account.BankAccountRepository;
import com.finova.audit.AuditedAction;
import com.finova.exception.BadRequestException;
import com.finova.exception.ResourceNotFoundException;
import com.finova.ledger.LedgerService;
import com.finova.notification.NotificationService;
import com.finova.savings.dto.SavingsDtos;
import com.finova.transaction.Transaction;
import com.finova.transaction.TransactionRepository;
import com.finova.transaction.TransactionStatus;
import com.finova.transaction.TransactionType;
import com.finova.user.User;
import com.finova.user.UserRepository;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SavingsAndCardsService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter REF_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final SavingsGoalRepository goalRepository;
    private final FixedDepositRepository fdRepository;
    private final VirtualCardRepository cardRepository;
    private final BankAccountRepository bankAccountRepository;
    private final TransactionRepository transactionRepository;
    private final LedgerService ledgerService;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public SavingsAndCardsService(
            SavingsGoalRepository goalRepository,
            FixedDepositRepository fdRepository,
            VirtualCardRepository cardRepository,
            BankAccountRepository bankAccountRepository,
            TransactionRepository transactionRepository,
            LedgerService ledgerService,
            UserRepository userRepository,
            NotificationService notificationService
    ) {
        this.goalRepository = goalRepository;
        this.fdRepository = fdRepository;
        this.cardRepository = cardRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.transactionRepository = transactionRepository;
        this.ledgerService = ledgerService;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    @AuditedAction(action = "SAVINGS_GOAL_CREATE", entityType = "SAVINGS_GOAL")
    public SavingsDtos.SavingsGoalResponse createGoal(UUID userId, SavingsDtos.CreateGoalRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        BankAccount linked = null;
        if (req.linkedAccountId() != null) {
            linked = bankAccountRepository.findByIdAndUserId(req.linkedAccountId(), userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
        }

        SavingsGoal goal = new SavingsGoal();
        goal.setUser(user);
        goal.setLinkedAccount(linked);
        goal.setGoalName(req.goalName().trim());
        goal.setTargetAmount(req.targetAmount().setScale(2, RoundingMode.HALF_UP));
        goal.setSavedAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        goal.setTargetDate(req.targetDate());
        goal.setStatus("ACTIVE");
        return SavingsDtos.SavingsGoalResponse.from(goalRepository.save(goal));
    }

    @Transactional(readOnly = true)
    public List<SavingsDtos.SavingsGoalResponse> listGoals(UUID userId) {
        return goalRepository.findByUserIdWithAccount(userId).stream()
                .map(SavingsDtos.SavingsGoalResponse::from)
                .toList();
    }

    @Transactional
    @AuditedAction(action = "SAVINGS_GOAL_CONTRIBUTE", entityType = "SAVINGS_GOAL")
    public SavingsDtos.SavingsGoalResponse contributeToGoal(UUID userId, UUID goalId, SavingsDtos.ContributeGoalRequest req) {
        SavingsGoal goal = goalRepository.findByIdAndUserIdForUpdate(goalId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Savings goal not found"));
        if (!"ACTIVE".equals(goal.getStatus())) {
            throw new BadRequestException("Cannot contribute to a " + goal.getStatus() + " savings goal.");
        }

        BankAccount account = bankAccountRepository.findByIdForUpdate(req.accountId())
                .filter(a -> a.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Selected bank account must be ACTIVE.");
        }

        BigDecimal amount = req.amount().setScale(2, RoundingMode.HALF_UP);
        if (account.getBalance().compareTo(amount) < 0) {
            throw new BadRequestException("Insufficient balance in account " + account.getAccountNumber());
        }

        account.setBalance(account.getBalance().subtract(amount));
        bankAccountRepository.save(account);

        String desc = "Savings goal contribution: " + goal.getGoalName();
        Transaction txn = recordAccountTransaction(userId, account, null, TransactionType.WITHDRAWAL, amount, "SAVINGS_GOAL", desc);
        ledgerService.recordCustomerWithdrawal(txn.getId(), account, amount, desc);

        goal.setSavedAmount(goal.getSavedAmount().add(amount));
        goal.setLinkedAccount(account);
        if (goal.getSavedAmount().compareTo(goal.getTargetAmount()) >= 0) {
            goal.setStatus("COMPLETED");
            notificationService.createNotification(
                    userId, "Savings Goal Achieved!", "You reached your goal '" + goal.getGoalName() + "'!", "GENERAL"
            );
        }
        return SavingsDtos.SavingsGoalResponse.from(goalRepository.save(goal));
    }

    @Transactional
    @AuditedAction(action = "SAVINGS_GOAL_REDEEM", entityType = "SAVINGS_GOAL")
    public SavingsDtos.SavingsGoalResponse redeemGoal(UUID userId, UUID goalId, UUID targetAccountId) {
        SavingsGoal goal = goalRepository.findByIdAndUserIdForUpdate(goalId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Savings goal not found"));
        if ("CANCELLED".equals(goal.getStatus())) {
            throw new BadRequestException("Savings goal is already cancelled/redeemed.");
        }

        BigDecimal savedAmount = goal.getSavedAmount();
        if (savedAmount.compareTo(BigDecimal.ZERO) > 0) {
            UUID resolvedId = targetAccountId != null
                    ? targetAccountId
                    : (goal.getLinkedAccount() != null ? goal.getLinkedAccount().getId() : null);
            if (resolvedId == null) {
                throw new BadRequestException("Select an ACTIVE bank account to receive redeemed goal funds.");
            }
            BankAccount dest = bankAccountRepository.findByIdForUpdate(resolvedId)
                    .filter(a -> a.getUser().getId().equals(userId))
                    .orElseThrow(() -> new ResourceNotFoundException("Destination bank account not found"));
            if (dest.getStatus() != AccountStatus.ACTIVE) {
                throw new BadRequestException("Destination bank account must be ACTIVE.");
            }
            dest.setBalance(dest.getBalance().add(savedAmount));
            bankAccountRepository.save(dest);

            String desc = "Savings goal payout: " + goal.getGoalName();
            Transaction txn = recordAccountTransaction(userId, null, dest, TransactionType.REFUND, savedAmount, "SAVINGS_GOAL", desc);
            ledgerService.recordCustomerDeposit(txn.getId(), dest, savedAmount, desc);
        }

        goal.setSavedAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        goal.setStatus("CANCELLED");
        return SavingsDtos.SavingsGoalResponse.from(goalRepository.save(goal));
    }

    @Transactional
    @AuditedAction(action = "FIXED_DEPOSIT_OPEN", entityType = "FIXED_DEPOSIT")
    public SavingsDtos.FixedDepositResponse openFixedDeposit(UUID userId, SavingsDtos.OpenFixedDepositRequest req) {
        BankAccount source = bankAccountRepository.findByIdForUpdate(req.accountId())
                .filter(a -> a.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Source bank account not found"));
        if (source.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Source bank account must be ACTIVE.");
        }

        BigDecimal principal = req.principalAmount().setScale(2, RoundingMode.HALF_UP);
        if (source.getBalance().compareTo(principal) < 0) {
            throw new BadRequestException("Insufficient balance to open Fixed Deposit.");
        }

        BigDecimal rate = determineFdRate(req.tenureMonths());
        BigDecimal maturityAmount = calculateFdMaturity(principal, rate, req.tenureMonths());

        source.setBalance(source.getBalance().subtract(principal));
        bankAccountRepository.save(source);

        String fdNumber = "FD-" + REF_DATE_FMT.format(Instant.now()) + "-" + (100000 + RANDOM.nextInt(900000));
        String desc = "Simulated Fixed Deposit booking (" + fdNumber + " @ " + rate + "%)";
        Transaction txn = recordAccountTransaction(userId, source, null, TransactionType.WITHDRAWAL, principal, "FIXED_DEPOSIT", desc);
        ledgerService.recordCustomerWithdrawal(txn.getId(), source, principal, desc);

        FixedDeposit fd = new FixedDeposit();
        fd.setFdNumber(fdNumber);
        fd.setUser(source.getUser());
        fd.setSourceAccount(source);
        fd.setPrincipalAmount(principal);
        fd.setAnnualInterestRate(rate);
        fd.setTenureMonths(req.tenureMonths());
        fd.setMaturityAmount(maturityAmount);
        fd.setMaturityDate(LocalDate.now(ZoneOffset.UTC).plusMonths(req.tenureMonths()));
        fd.setStatus("ACTIVE");
        fd.setCreatedTransactionId(txn.getId());
        FixedDeposit saved = fdRepository.save(fd);

        notificationService.createNotification(
                userId,
                "Fixed Deposit Booked",
                "Simulated FD " + fdNumber + " for ₹" + principal + " (" + req.tenureMonths() + "m @ " + rate
                        + "%). Projected maturity: ₹" + maturityAmount + ".",
                "GENERAL"
        );
        return SavingsDtos.FixedDepositResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<SavingsDtos.FixedDepositResponse> listFixedDeposits(UUID userId) {
        return fdRepository.findByUserIdWithAccount(userId).stream()
                .map(SavingsDtos.FixedDepositResponse::from)
                .toList();
    }

    @Transactional
    @AuditedAction(action = "FIXED_DEPOSIT_CLOSE", entityType = "FIXED_DEPOSIT")
    public SavingsDtos.FixedDepositResponse liquidateFixedDeposit(UUID userId, UUID fdId) {
        FixedDeposit fd = fdRepository.findByIdAndUserIdForUpdate(fdId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Fixed deposit not found"));
        if (!"ACTIVE".equals(fd.getStatus())) {
            throw new BadRequestException("Fixed deposit is already " + fd.getStatus() + ".");
        }

        BankAccount dest = bankAccountRepository.findByIdForUpdate(fd.getSourceAccount().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Source bank account not found"));
        if (dest.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Target bank account must be ACTIVE to receive FD proceeds.");
        }

        boolean matured = !LocalDate.now(ZoneOffset.UTC).isBefore(fd.getMaturityDate());
        BigDecimal payout = matured ? fd.getMaturityAmount() : fd.getPrincipalAmount();
        dest.setBalance(dest.getBalance().add(payout));
        bankAccountRepository.save(dest);

        String desc = (matured ? "FD maturity credit: " : "Premature FD liquidation refund: ") + fd.getFdNumber();
        Transaction txn = recordAccountTransaction(userId, null, dest, TransactionType.REFUND, payout, "FIXED_DEPOSIT", desc);
        ledgerService.recordCustomerDeposit(txn.getId(), dest, payout, desc);

        fd.setStatus(matured ? "MATURED" : "BROKEN");
        fd.setClosedAt(Instant.now());
        fd.setClosedTransactionId(txn.getId());
        return SavingsDtos.FixedDepositResponse.from(fdRepository.save(fd));
    }

    @Transactional
    @AuditedAction(action = "VIRTUAL_CARD_ISSUE", entityType = "VIRTUAL_CARD")
    public SavingsDtos.VirtualCardResponse issueVirtualCard(UUID userId, UUID accountId) {
        BankAccount account = bankAccountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Virtual card can only be issued for an ACTIVE account.");
        }
        return cardRepository.findByBankAccountId(accountId)
                .map(SavingsDtos.VirtualCardResponse::from)
                .orElseGet(() -> {
                    VirtualCard card = new VirtualCard();
                    card.setUser(account.getUser());
                    card.setBankAccount(account);
                    String last4 = String.format("%04d", RANDOM.nextInt(10000));
                    card.setMaskedCardNumber("4532 •••• •••• " + last4);
                    card.setCardHolderName(account.getUser().getFullName().toUpperCase());
                    LocalDate exp = LocalDate.now(ZoneOffset.UTC).plusYears(4);
                    card.setExpiryMonthYear(String.format("%02d/%02d", exp.getMonthValue(), exp.getYear() % 100));
                    return SavingsDtos.VirtualCardResponse.from(cardRepository.save(card));
                });
    }

    @Transactional(readOnly = true)
    public List<SavingsDtos.VirtualCardResponse> listVirtualCards(UUID userId) {
        return cardRepository.findByUserIdWithAccount(userId).stream()
                .map(SavingsDtos.VirtualCardResponse::from)
                .toList();
    }

    @Transactional
    @AuditedAction(action = "VIRTUAL_CARD_CONTROLS_UPDATE", entityType = "VIRTUAL_CARD")
    public SavingsDtos.VirtualCardResponse updateCardControls(
            UUID userId, UUID cardId, SavingsDtos.UpdateVirtualCardRequest req
    ) {
        VirtualCard card = cardRepository.findByIdAndUserId(cardId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Virtual card not found"));
        card.setOnlinePaymentsEnabled(req.onlinePaymentsEnabled());
        card.setInternationalEnabled(req.internationalEnabled());
        card.setContactlessEnabled(req.contactlessEnabled());
        card.setFrozen(req.frozen());
        card.setDailyLimit(req.dailyLimit().setScale(2, RoundingMode.HALF_UP));
        return SavingsDtos.VirtualCardResponse.from(cardRepository.save(card));
    }

    private BigDecimal determineFdRate(int tenureMonths) {
        if (tenureMonths >= 36) {
            return new BigDecimal("7.35");
        }
        if (tenureMonths >= 24) {
            return new BigDecimal("7.10");
        }
        if (tenureMonths >= 12) {
            return new BigDecimal("6.85");
        }
        return new BigDecimal("6.25");
    }

    private BigDecimal calculateFdMaturity(BigDecimal principal, BigDecimal annualRate, int months) {
        // Simulated quarterly compounding: P * (1 + r/400)^(months / 3)
        double years = months / 12.0;
        double rate = annualRate.doubleValue() / 100.0;
        double factor = Math.pow(1.0 + (rate / 4.0), 4.0 * years);
        return principal.multiply(BigDecimal.valueOf(factor), MathContext.DECIMAL128).setScale(2, RoundingMode.HALF_UP);
    }

    private Transaction recordAccountTransaction(
            UUID userId,
            BankAccount source,
            BankAccount dest,
            TransactionType type,
            BigDecimal amount,
            String category,
            String description
    ) {
        Instant now = Instant.now();
        Transaction txn = new Transaction();
        txn.setReferenceNumber("TXN-" + REF_DATE_FMT.format(now) + "-" + (10000000L + RANDOM.nextInt(90000000)));
        txn.setInitiatedByUserId(userId);
        txn.setSourceAccount(source);
        txn.setDestinationAccount(dest);
        txn.setTransactionType(type);
        txn.setStatus(TransactionStatus.SUCCESS);
        txn.setAmount(amount);
        txn.setCurrency("INR");
        txn.setCategory(category);
        txn.setDescription(description);
        txn.setCompletedAt(now);
        return transactionRepository.save(txn);
    }
}

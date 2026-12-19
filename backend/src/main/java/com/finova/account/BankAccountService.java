package com.finova.account;

import com.finova.account.dto.BankAccountResponse;
import com.finova.account.dto.CreateAccountRequest;
import com.finova.account.dto.UpdateAccountLimitRequest;
import com.finova.audit.AuditOutcome;
import com.finova.audit.AuditService;
import com.finova.exception.BadRequestException;
import com.finova.exception.ResourceNotFoundException;
import com.finova.ledger.LedgerService;
import com.finova.notification.NotificationService;
import com.finova.user.KycStatus;
import com.finova.user.User;
import com.finova.user.UserRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BankAccountService {

    private static final BigDecimal DEFAULT_SAVINGS_LIMIT = new BigDecimal("100000.00");
    private static final BigDecimal DEFAULT_CURRENT_LIMIT = new BigDecimal("250000.00");

    private final BankAccountRepository bankAccountRepository;
    private final UserRepository userRepository;
    private final AccountNumberGenerator accountNumberGenerator;
    private final ActiveLoanCheckService activeLoanCheckService;
    private final LedgerService ledgerService;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public BankAccountService(
            BankAccountRepository bankAccountRepository,
            UserRepository userRepository,
            AccountNumberGenerator accountNumberGenerator,
            ActiveLoanCheckService activeLoanCheckService,
            LedgerService ledgerService,
            AuditService auditService,
            NotificationService notificationService
    ) {
        this.bankAccountRepository = bankAccountRepository;
        this.userRepository = userRepository;
        this.accountNumberGenerator = accountNumberGenerator;
        this.activeLoanCheckService = activeLoanCheckService;
        this.ledgerService = ledgerService;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional
    public BankAccountResponse createAccount(UUID userId, CreateAccountRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.getKycStatus() != KycStatus.VERIFIED) {
            throw new BadRequestException("KYC verification must be approved before opening a bank account.");
        }

        BankAccount account = new BankAccount();
        account.setUser(user);
        account.setAccountType(request.accountType());
        account.setAccountNumber(accountNumberGenerator.generateUniqueAccountNumber(request.accountType()));
        account.setIfscCode(accountNumberGenerator.generateSimulatedIfsc(request.accountType()));
        account.setStatus(AccountStatus.ACTIVE);
        account.setBalance(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        account.setCurrency("INR");

        BigDecimal limit = request.dailyTransferLimit() != null
                ? request.dailyTransferLimit().setScale(2, RoundingMode.HALF_UP)
                : (request.accountType() == AccountType.CURRENT ? DEFAULT_CURRENT_LIMIT : DEFAULT_SAVINGS_LIMIT);
        account.setDailyTransferLimit(limit);

        BankAccount saved = bankAccountRepository.save(account);
        ledgerService.createCustomerLedgerAccount(saved);

        notificationService.createNotification(
                user.getId(),
                "Bank Account Opened",
                "Your new " + saved.getAccountType() + " account (" + saved.getAccountNumber() + ") is now ACTIVE.",
                "ACCOUNT"
        );
        auditService.record(
                user.getId(),
                user.getEmail(),
                "ACCOUNT_CREATE",
                "BANK_ACCOUNT",
                saved.getId().toString(),
                AuditOutcome.SUCCESS,
                "Created " + saved.getAccountType() + " account " + saved.getAccountNumber(),
                null
        );

        return BankAccountResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<BankAccountResponse> listCustomerAccounts(UUID userId) {
        return bankAccountRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(BankAccountResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public BankAccountResponse getCustomerAccount(UUID userId, UUID accountId) {
        BankAccount account = bankAccountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
        return BankAccountResponse.from(account);
    }

    @Transactional(readOnly = true)
    public Map<String, String> lookupActiveAccountForBeneficiary(String accountNumber) {
        BankAccount account = bankAccountRepository.findByAccountNumber(accountNumber.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Target bank account not found"));

        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Target bank account is " + account.getStatus() + " and cannot receive transfers.");
        }

        return Map.of(
                "accountNumber", account.getAccountNumber(),
                "ifscCode", account.getIfscCode(),
                "accountHolderName", account.getUser().getFullName(),
                "accountType", account.getAccountType().name(),
                "currency", account.getCurrency(),
                "status", account.getStatus().name()
        );
    }

    @Transactional
    public BankAccountResponse updateDailyLimit(UUID userId, UUID accountId, UpdateAccountLimitRequest request) {
        BankAccount account = bankAccountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
        if (account.getStatus() == AccountStatus.CLOSED || account.getStatus() == AccountStatus.FROZEN) {
            throw new BadRequestException("Cannot update transfer limit for a " + account.getStatus() + " account.");
        }
        account.setDailyTransferLimit(request.dailyTransferLimit().setScale(2, RoundingMode.HALF_UP));
        return BankAccountResponse.from(bankAccountRepository.save(account));
    }

    @Transactional
    public BankAccountResponse activateAccount(UUID userId, UUID accountId) {
        BankAccount account = bankAccountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
        if (account.getStatus() == AccountStatus.FROZEN) {
            throw new BadRequestException("Frozen accounts can only be unfrozen by an administrator.");
        }
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new BadRequestException("Closed accounts cannot be reactivated.");
        }
        account.setStatus(AccountStatus.ACTIVE);
        return BankAccountResponse.from(bankAccountRepository.save(account));
    }

    @Transactional
    public BankAccountResponse closeAccount(UUID userId, UUID accountId) {
        BankAccount account = bankAccountRepository.findByIdForUpdate(accountId)
                .filter(a -> a.getUser().getId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
        return closeValidatedAccount(account, userId, account.getUser().getEmail(), false);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public BankAccountResponse adminCloseAccount(UUID accountId, UUID adminId, String adminEmail) {
        BankAccount account = bankAccountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
        return closeValidatedAccount(account, adminId, adminEmail, true);
    }

    private BankAccountResponse closeValidatedAccount(BankAccount account, UUID actorId, String actorEmail, boolean isAdmin) {
        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new BadRequestException("Account is already closed.");
        }
        if (!isAdmin && account.getStatus() == AccountStatus.FROZEN) {
            throw new BadRequestException("Frozen accounts cannot be closed until unfrozen by an administrator.");
        }
        if (account.getBalance().compareTo(BigDecimal.ZERO) != 0) {
            throw new BadRequestException("Account balance must be zero before closing. Current balance: " + account.getBalance());
        }
        if (activeLoanCheckService.hasActiveLoansForUser(account.getUser().getId())) {
            throw new BadRequestException("Cannot close account while active loans remain open.");
        }

        account.setStatus(AccountStatus.CLOSED);
        account.setClosedAt(Instant.now());
        BankAccount saved = bankAccountRepository.save(account);

        auditService.record(
                actorId,
                actorEmail,
                "ACCOUNT_CLOSE",
                "BANK_ACCOUNT",
                saved.getId().toString(),
                AuditOutcome.SUCCESS,
                "Closed account " + saved.getAccountNumber(),
                null
        );
        return BankAccountResponse.from(saved);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public BankAccountResponse freezeAccount(UUID accountId, UUID adminId, String adminEmail, String reason) {
        BankAccount account = bankAccountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));

        if (account.getStatus() == AccountStatus.CLOSED) {
            throw new BadRequestException("Closed accounts cannot be frozen.");
        }
        account.setStatus(AccountStatus.FROZEN);
        BankAccount saved = bankAccountRepository.save(account);

        notificationService.createNotification(
                account.getUser().getId(),
                "Account Frozen",
                "Your account " + account.getAccountNumber() + " has been frozen by administration."
                        + (reason != null && !reason.isBlank() ? " Reason: " + reason : ""),
                "SECURITY"
        );
        auditService.record(
                adminId,
                adminEmail,
                "ACCOUNT_FREEZE",
                "BANK_ACCOUNT",
                saved.getId().toString(),
                AuditOutcome.SUCCESS,
                "Froze account " + saved.getAccountNumber() + (reason != null ? " (" + reason + ")" : ""),
                null
        );
        return BankAccountResponse.from(saved);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public BankAccountResponse unfreezeAccount(UUID accountId, UUID adminId, String adminEmail) {
        BankAccount account = bankAccountRepository.findByIdForUpdate(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));

        if (account.getStatus() != AccountStatus.FROZEN) {
            throw new BadRequestException("Only frozen accounts can be unfrozen.");
        }
        account.setStatus(AccountStatus.ACTIVE);
        BankAccount saved = bankAccountRepository.save(account);

        notificationService.createNotification(
                account.getUser().getId(),
                "Account Unfrozen",
                "Your account " + account.getAccountNumber() + " is now ACTIVE.",
                "ACCOUNT"
        );
        auditService.record(
                adminId,
                adminEmail,
                "ACCOUNT_UNFREEZE",
                "BANK_ACCOUNT",
                saved.getId().toString(),
                AuditOutcome.SUCCESS,
                "Unfroze account " + saved.getAccountNumber(),
                null
        );
        return BankAccountResponse.from(saved);
    }
}

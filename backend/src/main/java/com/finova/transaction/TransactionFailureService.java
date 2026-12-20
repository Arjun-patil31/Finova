package com.finova.transaction;

import com.finova.account.BankAccount;
import com.finova.account.BankAccountRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Random;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records FAILED transaction attempts in an independent transaction so failed
 * operations never commit partial balance or ledger changes while preserving audit visibility.
 */
@Service
public class TransactionFailureService {

    private static final DateTimeFormatter REF_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);
    private final Random random = new Random();

    private final TransactionRepository transactionRepository;
    private final BankAccountRepository bankAccountRepository;

    public TransactionFailureService(
            TransactionRepository transactionRepository,
            BankAccountRepository bankAccountRepository
    ) {
        this.transactionRepository = transactionRepository;
        this.bankAccountRepository = bankAccountRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Transaction recordFailure(
            UUID userId,
            UUID sourceAccountId,
            UUID destinationAccountId,
            TransactionType type,
            BigDecimal amount,
            String description,
            String failureReason
    ) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        BankAccount source = sourceAccountId != null ? bankAccountRepository.findById(sourceAccountId).orElse(null) : null;
        BankAccount dest = destinationAccountId != null ? bankAccountRepository.findById(destinationAccountId).orElse(null) : null;

        Transaction failed = new Transaction();
        failed.setReferenceNumber("TXN-FAIL-" + REF_DATE_FMT.format(Instant.now()) + "-" + (100000 + random.nextInt(900000)));
        failed.setInitiatedByUserId(userId);
        failed.setSourceAccount(source);
        failed.setDestinationAccount(dest);
        failed.setTransactionType(type);
        failed.setStatus(TransactionStatus.FAILED);
        failed.setAmount(amount);
        failed.setCurrency("INR");
        failed.setCategory(type.name());
        failed.setDescription(description);
        failed.setFailureReason(failureReason != null && failureReason.length() > 255
                ? failureReason.substring(0, 255)
                : failureReason);
        failed.setCompletedAt(Instant.now());
        return transactionRepository.save(failed);
    }
}

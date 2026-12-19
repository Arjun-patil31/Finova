package com.finova.ledger;

import com.finova.account.BankAccount;
import com.finova.account.BankAccountRepository;
import com.finova.exception.BadRequestException;
import com.finova.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LedgerService {

    public static final String SYS_CASH_CLEARING = "SYS_CASH_CLEARING";
    public static final String SYS_LOAN_DISBURSEMENT = "SYS_LOAN_DISBURSEMENT";
    public static final String SYS_INTEREST_INCOME = "SYS_INTEREST_INCOME";

    private final LedgerAccountRepository ledgerAccountRepository;
    private final LedgerEntryRepository ledgerEntryRepository;
    private final BankAccountRepository bankAccountRepository;

    public LedgerService(
            LedgerAccountRepository ledgerAccountRepository,
            LedgerEntryRepository ledgerEntryRepository,
            BankAccountRepository bankAccountRepository
    ) {
        this.ledgerAccountRepository = ledgerAccountRepository;
        this.ledgerEntryRepository = ledgerEntryRepository;
        this.bankAccountRepository = bankAccountRepository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public LedgerAccount createCustomerLedgerAccount(BankAccount bankAccount) {
        LedgerAccount la = new LedgerAccount();
        la.setBankAccount(bankAccount);
        la.setLedgerCode("CUST_" + bankAccount.getAccountNumber());
        la.setAccountName(bankAccount.getUser().getFullName() + " (" + bankAccount.getAccountType() + ")");
        la.setLedgerType(LedgerAccountType.CUSTOMER_LIABILITY);
        la.setCurrency(bankAccount.getCurrency());
        la.setBalance(bankAccount.getBalance().setScale(2, RoundingMode.HALF_UP));
        return ledgerAccountRepository.save(la);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordCustomerDeposit(UUID transactionId, BankAccount customerAccount, BigDecimal amount, String description) {
        UUID clearingId = ledgerAccountRepository.findIdByLedgerCode(SYS_CASH_CLEARING)
                .orElseThrow(() -> new IllegalStateException("System cash clearing ledger account missing"));
        UUID customerLedgerId = ledgerAccountRepository.findIdByBankAccountId(customerAccount.getId())
                .orElseThrow(() -> new IllegalStateException("Customer ledger account missing"));

        postBalancedEntries(transactionId, clearingId, customerLedgerId, amount, customerAccount.getCurrency(), description);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordCustomerWithdrawal(UUID transactionId, BankAccount customerAccount, BigDecimal amount, String description) {
        UUID clearingId = ledgerAccountRepository.findIdByLedgerCode(SYS_CASH_CLEARING)
                .orElseThrow(() -> new IllegalStateException("System cash clearing ledger account missing"));
        UUID customerLedgerId = ledgerAccountRepository.findIdByBankAccountId(customerAccount.getId())
                .orElseThrow(() -> new IllegalStateException("Customer ledger account missing"));

        postBalancedEntries(transactionId, customerLedgerId, clearingId, amount, customerAccount.getCurrency(), description);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordCustomerTransfer(
            UUID transactionId,
            BankAccount sourceAccount,
            BankAccount destinationAccount,
            BigDecimal amount,
            String description
    ) {
        UUID sourceLedgerId = ledgerAccountRepository.findIdByBankAccountId(sourceAccount.getId())
                .orElseThrow(() -> new IllegalStateException("Source ledger account missing"));
        UUID destLedgerId = ledgerAccountRepository.findIdByBankAccountId(destinationAccount.getId())
                .orElseThrow(() -> new IllegalStateException("Destination ledger account missing"));

        postBalancedEntries(transactionId, sourceLedgerId, destLedgerId, amount, sourceAccount.getCurrency(), description);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordLoanDisbursement(
            UUID transactionId,
            BankAccount disbursementAccount,
            BigDecimal principalAmount,
            String description
    ) {
        UUID loanPoolId = ledgerAccountRepository.findIdByLedgerCode(SYS_LOAN_DISBURSEMENT)
                .orElseThrow(() -> new IllegalStateException("System loan disbursement ledger account missing"));
        UUID customerLedgerId = ledgerAccountRepository.findIdByBankAccountId(disbursementAccount.getId())
                .orElseThrow(() -> new IllegalStateException("Customer ledger account missing"));

        postBalancedEntries(transactionId, loanPoolId, customerLedgerId, principalAmount, disbursementAccount.getCurrency(), description);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordEmiRepayment(
            UUID transactionId,
            BankAccount repaymentAccount,
            BigDecimal principalPaid,
            BigDecimal interestAndPenaltyPaid,
            String description
    ) {
        BigDecimal normalizedPrincipal = principalPaid != null
                ? principalPaid.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal normalizedRevenue = interestAndPenaltyPaid != null
                ? interestAndPenaltyPaid.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = normalizedPrincipal.add(normalizedRevenue);

        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("EMI ledger repayment amount must be positive.");
        }

        UUID customerLedgerId = ledgerAccountRepository.findIdByBankAccountId(repaymentAccount.getId())
                .orElseThrow(() -> new IllegalStateException("Customer ledger account missing"));
        UUID loanPoolId = ledgerAccountRepository.findIdByLedgerCode(SYS_LOAN_DISBURSEMENT)
                .orElseThrow(() -> new IllegalStateException("System loan disbursement ledger account missing"));
        UUID interestRevenueId = ledgerAccountRepository.findIdByLedgerCode(SYS_INTEREST_INCOME)
                .orElseThrow(() -> new IllegalStateException("System interest income ledger account missing"));

        List<UUID> distinctIds = java.util.stream.Stream.of(customerLedgerId, loanPoolId, interestRevenueId)
                .distinct()
                .sorted()
                .toList();

        java.util.Map<UUID, LedgerAccount> locked = new java.util.HashMap<>();
        for (UUID id : distinctIds) {
            LedgerAccount acc = ledgerAccountRepository.findByIdForUpdate(id)
                    .orElseThrow(() -> new IllegalStateException("Ledger account not found: " + id));
            locked.put(id, acc);
        }

        LedgerAccount customerLedger = locked.get(customerLedgerId);
        LedgerAccount loanPool = locked.get(loanPoolId);
        LedgerAccount interestLedger = locked.get(interestRevenueId);

        List<LedgerEntry> entries = new java.util.ArrayList<>();
        customerLedger.setBalance(customerLedger.getBalance().subtract(total));
        entries.add(new LedgerEntry(
                transactionId, customerLedger, LedgerEntryType.DEBIT, total,
                repaymentAccount.getCurrency(), customerLedger.getBalance(), description
        ));

        if (normalizedPrincipal.compareTo(BigDecimal.ZERO) > 0) {
            loanPool.setBalance(loanPool.getBalance().add(normalizedPrincipal));
            entries.add(new LedgerEntry(
                    transactionId, loanPool, LedgerEntryType.CREDIT, normalizedPrincipal,
                    repaymentAccount.getCurrency(), loanPool.getBalance(), description + " [Principal]"
            ));
        }

        if (normalizedRevenue.compareTo(BigDecimal.ZERO) > 0) {
            interestLedger.setBalance(interestLedger.getBalance().add(normalizedRevenue));
            entries.add(new LedgerEntry(
                    transactionId, interestLedger, LedgerEntryType.CREDIT, normalizedRevenue,
                    repaymentAccount.getCurrency(), interestLedger.getBalance(), description + " [Interest/Penalty]"
            ));
        }

        ledgerAccountRepository.saveAll(locked.values());
        ledgerEntryRepository.saveAll(entries);
    }

    private void postBalancedEntries(
            UUID transactionId,
            UUID debitLedgerAccountId,
            UUID creditLedgerAccountId,
            BigDecimal amount,
            String currency,
            String description
    ) {
        if (debitLedgerAccountId.equals(creditLedgerAccountId)) {
            throw new BadRequestException("Debit and credit ledger accounts must be distinct.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Ledger amount must be positive.");
        }

        UUID minId = debitLedgerAccountId.compareTo(creditLedgerAccountId) <= 0 ? debitLedgerAccountId : creditLedgerAccountId;
        UUID maxId = minId.equals(debitLedgerAccountId) ? creditLedgerAccountId : debitLedgerAccountId;

        LedgerAccount minAcct = ledgerAccountRepository.findByIdForUpdate(minId)
                .orElseThrow(() -> new IllegalStateException("Ledger account not found"));
        LedgerAccount maxAcct = ledgerAccountRepository.findByIdForUpdate(maxId)
                .orElseThrow(() -> new IllegalStateException("Ledger account not found"));

        LedgerAccount debitAccount = debitLedgerAccountId.equals(minId) ? minAcct : maxAcct;
        LedgerAccount creditAccount = debitLedgerAccountId.equals(minId) ? maxAcct : minAcct;

        debitAccount.setBalance(debitAccount.getBalance().subtract(amount));
        creditAccount.setBalance(creditAccount.getBalance().add(amount));
        ledgerAccountRepository.saveAll(List.of(debitAccount, creditAccount));

        LedgerEntry debitEntry = new LedgerEntry(
                transactionId,
                debitAccount,
                LedgerEntryType.DEBIT,
                amount,
                currency,
                debitAccount.getBalance(),
                description
        );
        LedgerEntry creditEntry = new LedgerEntry(
                transactionId,
                creditAccount,
                LedgerEntryType.CREDIT,
                amount,
                currency,
                creditAccount.getBalance(),
                description
        );
        ledgerEntryRepository.saveAll(List.of(debitEntry, creditEntry));
    }

    @Transactional(readOnly = true)
    public Page<LedgerEntryResponse> listAccountLedger(UUID userId, boolean isAdmin, UUID accountId, Pageable pageable) {
        BankAccount account = bankAccountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));

        if (!isAdmin && !account.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Bank account not found");
        }
        return ledgerEntryRepository.findByBankAccountIdOrderByCreatedAtDesc(accountId, pageable)
                .map(LedgerEntryResponse::from);
    }

    @Transactional(readOnly = true)
    public List<LedgerEntryResponse> listEntriesForTransaction(UUID userId, boolean isAdmin, UUID transactionId) {
        List<LedgerEntry> entries = ledgerEntryRepository.findByTransactionIdWithAccount(transactionId);
        if (entries.isEmpty()) {
            throw new ResourceNotFoundException("Ledger entries not found for transaction");
        }
        if (!isAdmin) {
            boolean ownsAnEntry = entries.stream()
                    .anyMatch(e -> e.getLedgerAccount().getBankAccount() != null
                            && e.getLedgerAccount().getBankAccount().getUser().getId().equals(userId));
            if (!ownsAnEntry) {
                throw new ResourceNotFoundException("Ledger entries not found for transaction");
            }
        }
        return entries.stream().map(LedgerEntryResponse::from).toList();
    }
}

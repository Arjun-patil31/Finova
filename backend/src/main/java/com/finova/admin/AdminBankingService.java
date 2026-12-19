package com.finova.admin;

import com.finova.account.AccountStatus;
import com.finova.account.BankAccountRepository;
import com.finova.account.BankAccountService;
import com.finova.account.dto.BankAccountResponse;
import com.finova.transaction.Transaction;
import com.finova.transaction.TransactionRepository;
import com.finova.transaction.TransactionType;
import com.finova.transaction.dto.TransactionResponse;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminBankingService {

    private final BankAccountRepository bankAccountRepository;
    private final BankAccountService bankAccountService;
    private final TransactionRepository transactionRepository;

    public AdminBankingService(
            BankAccountRepository bankAccountRepository,
            BankAccountService bankAccountService,
            TransactionRepository transactionRepository
    ) {
        this.bankAccountRepository = bankAccountRepository;
        this.bankAccountService = bankAccountService;
        this.transactionRepository = transactionRepository;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Page<BankAccountResponse> listAccounts(AccountStatus status, String search, Pageable pageable) {
        String pattern = (search == null || search.isBlank())
                ? "%"
                : "%" + search.trim().toLowerCase() + "%";
        return bankAccountRepository.searchCustomerAccounts(status, pattern, pageable)
                .map(BankAccountResponse::from);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public BankAccountResponse freezeAccount(UUID accountId, UUID adminId, String adminEmail, String reason) {
        return bankAccountService.freezeAccount(accountId, adminId, adminEmail, reason);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public BankAccountResponse unfreezeAccount(UUID accountId, UUID adminId, String adminEmail) {
        return bankAccountService.unfreezeAccount(accountId, adminId, adminEmail);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public BankAccountResponse closeAccount(UUID accountId, UUID adminId, String adminEmail) {
        return bankAccountService.adminCloseAccount(accountId, adminId, adminEmail);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Page<TransactionResponse> listTransactions(TransactionType type, String search, Pageable pageable) {
        Specification<Transaction> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (type != null) {
                predicates.add(cb.equal(root.get("transactionType"), type));
            }
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("referenceNumber")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return transactionRepository.findAll(spec, pageable)
                .map(t -> TransactionResponse.from(t, null, false));
    }
}

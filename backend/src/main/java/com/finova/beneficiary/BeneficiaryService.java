package com.finova.beneficiary;

import com.finova.account.AccountStatus;
import com.finova.account.BankAccount;
import com.finova.account.BankAccountRepository;
import com.finova.beneficiary.dto.BeneficiaryResponse;
import com.finova.beneficiary.dto.CreateBeneficiaryRequest;
import com.finova.exception.BadRequestException;
import com.finova.exception.ConflictException;
import com.finova.exception.ResourceNotFoundException;
import com.finova.transaction.Transaction;
import com.finova.transaction.TransactionRepository;
import com.finova.transaction.TransactionType;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BeneficiaryService {

    private final BeneficiaryRepository beneficiaryRepository;
    private final BankAccountRepository bankAccountRepository;
    private final TransactionRepository transactionRepository;

    public BeneficiaryService(
            BeneficiaryRepository beneficiaryRepository,
            BankAccountRepository bankAccountRepository,
            TransactionRepository transactionRepository
    ) {
        this.beneficiaryRepository = beneficiaryRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public BeneficiaryResponse addBeneficiary(UUID userId, CreateBeneficiaryRequest request) {
        String acctNum = request.accountNumber().trim();
        String ifsc = request.ifscCode().trim().toUpperCase();

        BankAccount target = bankAccountRepository.findByAccountNumber(acctNum)
                .orElseThrow(() -> new BadRequestException("No valid customer bank account found with account number: " + acctNum));

        if (target.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException("Cannot add beneficiary: target account status is " + target.getStatus());
        }
        if (!target.getIfscCode().equalsIgnoreCase(ifsc)) {
            throw new BadRequestException("IFSC code does not match the beneficiary account.");
        }
        if (target.getUser().getId().equals(userId)) {
            throw new BadRequestException("You cannot add your own account as an external beneficiary.");
        }
        if (beneficiaryRepository.existsByOwnerUserIdAndAccountNumber(userId, acctNum)) {
            throw new ConflictException("This account number is already saved in your beneficiaries.");
        }

        Beneficiary beneficiary = new Beneficiary();
        beneficiary.setOwnerUserId(userId);
        beneficiary.setBeneficiaryName(request.beneficiaryName().trim());
        beneficiary.setAccountNumber(acctNum);
        beneficiary.setIfscCode(ifsc);
        beneficiary.setNickname(request.nickname() != null ? request.nickname().trim() : null);

        Beneficiary saved = beneficiaryRepository.save(beneficiary);
        return BeneficiaryResponse.from(saved, target.getStatus());
    }

    @Transactional(readOnly = true)
    public List<BeneficiaryResponse> listBeneficiaries(UUID userId, String search) {
        String q = (search == null || search.isBlank()) ? null : search.trim().toLowerCase();
        return beneficiaryRepository.findByOwnerUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(b -> q == null
                        || b.getBeneficiaryName().toLowerCase().contains(q)
                        || b.getAccountNumber().toLowerCase().contains(q)
                        || (b.getNickname() != null && b.getNickname().toLowerCase().contains(q)))
                .map(b -> {
                    AccountStatus status = bankAccountRepository.findByAccountNumber(b.getAccountNumber())
                            .map(BankAccount::getStatus)
                            .orElse(AccountStatus.CLOSED);
                    return BeneficiaryResponse.from(b, status);
                })
                .toList();
    }

    @Transactional
    public void deleteBeneficiary(UUID userId, UUID beneficiaryId) {
        Beneficiary beneficiary = beneficiaryRepository.findByIdAndOwnerUserId(beneficiaryId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Beneficiary not found"));
        beneficiaryRepository.delete(beneficiary);
    }

    @Transactional(readOnly = true)
    public List<Map<String, String>> listRecentRecipients(UUID userId) {
        List<Transaction> txns = transactionRepository.findAllForUser(userId);
        Map<String, Map<String, String>> uniqueRecipients = new LinkedHashMap<>();

        for (Transaction t : txns) {
            if (t.getTransactionType() != TransactionType.TRANSFER || t.getDestinationAccount() == null) {
                continue;
            }
            boolean isSender = t.getSourceAccount() != null
                    && t.getSourceAccount().getUser().getId().equals(userId);
            if (!isSender) {
                continue;
            }
            BankAccount dest = t.getDestinationAccount();
            if (dest.getUser().getId().equals(userId)) {
                continue;
            }
            uniqueRecipients.putIfAbsent(dest.getAccountNumber(), Map.of(
                    "accountNumber", dest.getAccountNumber(),
                    "ifscCode", dest.getIfscCode(),
                    "recipientName", dest.getUser().getFullName(),
                    "status", dest.getStatus().name()
            ));
            if (uniqueRecipients.size() >= 6) {
                break;
            }
        }
        return List.copyOf(uniqueRecipients.values());
    }
}

package com.finova.account;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

@Component
public class AccountNumberGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();
    private final BankAccountRepository bankAccountRepository;

    public AccountNumberGenerator(BankAccountRepository bankAccountRepository) {
        this.bankAccountRepository = bankAccountRepository;
    }

    public String generateUniqueAccountNumber(AccountType accountType) {
        String prefix = accountType == AccountType.CURRENT ? "4020" : "4010";
        for (int attempt = 0; attempt < 20; attempt++) {
            StringBuilder sb = new StringBuilder(prefix);
            for (int i = 0; i < 10; i++) {
                sb.append(RANDOM.nextInt(10));
            }
            String candidate = sb.toString();
            if (!bankAccountRepository.existsByAccountNumber(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate unique account number");
    }

    public String generateSimulatedIfsc(AccountType accountType) {
        int branchSuffix = accountType == AccountType.CURRENT ? 201 : 101;
        return String.format("FINV000%04d", branchSuffix);
    }
}

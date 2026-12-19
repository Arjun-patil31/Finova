package com.finova.account;

import com.finova.loan.LoanRepository;
import com.finova.loan.LoanStatus;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Checks whether a customer has ACTIVE loans blocking bank account closure.
 */
@Service
public class ActiveLoanCheckService {

    private final LoanRepository loanRepository;

    public ActiveLoanCheckService(LoanRepository loanRepository) {
        this.loanRepository = loanRepository;
    }

    public boolean hasActiveLoansForUser(UUID userId) {
        return loanRepository.existsByUserIdAndStatus(userId, LoanStatus.ACTIVE);
    }
}

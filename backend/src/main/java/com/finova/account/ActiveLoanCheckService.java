package com.finova.account;

import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Checks whether a bank account or customer has active loans blocking closure.
 * Will query the loans module once Phase 3/4 loan origination is enabled.
 */
@Service
public class ActiveLoanCheckService {

    public boolean hasActiveLoansForUser(UUID userId) {
        return false;
    }
}

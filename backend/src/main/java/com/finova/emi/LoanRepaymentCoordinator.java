package com.finova.emi;

import com.finova.emi.dto.EarlyCloseRequest;
import com.finova.emi.dto.LoanPaymentResponse;
import com.finova.emi.dto.PayEmiRequest;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

/**
 * Non-transactional facade for idempotent EMI payments and early loan closure.
 */
@Component
public class LoanRepaymentCoordinator {

    private final LoanRepaymentService loanRepaymentService;

    public LoanRepaymentCoordinator(LoanRepaymentService loanRepaymentService) {
        this.loanRepaymentService = loanRepaymentService;
    }

    public LoanPaymentResponse payEmi(UUID userId, UUID loanId, PayEmiRequest request, String headerIdempotencyKey) {
        String key = resolveKey(headerIdempotencyKey, request.idempotencyKey());
        try {
            return loanRepaymentService.executeEmiPayment(userId, loanId, request, LoanPaymentMode.MANUAL_EMI, key);
        } catch (DataIntegrityViolationException ex) {
            if (key != null) {
                return loanRepaymentService.findIdempotentPaymentReplay(userId, key).orElseThrow(() -> ex);
            }
            throw ex;
        }
    }

    public LoanPaymentResponse earlyClose(UUID userId, UUID loanId, EarlyCloseRequest request, String headerIdempotencyKey) {
        String key = resolveKey(headerIdempotencyKey, request.idempotencyKey());
        try {
            return loanRepaymentService.executeEarlyClosure(userId, loanId, request, key);
        } catch (DataIntegrityViolationException ex) {
            if (key != null) {
                return loanRepaymentService.findIdempotentPaymentReplay(userId, key).orElseThrow(() -> ex);
            }
            throw ex;
        }
    }

    private String resolveKey(String headerKey, String bodyKey) {
        if (headerKey != null && !headerKey.isBlank()) {
            return headerKey.trim();
        }
        if (bodyKey != null && !bodyKey.isBlank()) {
            return bodyKey.trim();
        }
        return null;
    }
}

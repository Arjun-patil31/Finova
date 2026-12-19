package com.finova.transaction;

import com.finova.transaction.dto.DepositWithdrawRequest;
import com.finova.transaction.dto.TransactionResponse;
import com.finova.transaction.dto.TransferRequest;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

/**
 * Non-transactional facade that handles concurrent duplicate Idempotency-Key races
 * cleanly outside the rolled-back database transaction.
 */
@Component
public class TransactionCoordinator {

    private final TransactionService transactionService;

    public TransactionCoordinator(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    public TransactionResponse deposit(UUID userId, DepositWithdrawRequest request, String idempotencyKey) {
        String key = resolveKey(idempotencyKey, request.idempotencyKey());
        try {
            return transactionService.executeDeposit(userId, request, key);
        } catch (DataIntegrityViolationException ex) {
            if (key != null) {
                String hash = transactionService.buildDepositPayloadHash(request.accountId(), request.amount());
                return transactionService.findIdempotentReplay(userId, key, hash).orElseThrow(() -> ex);
            }
            throw ex;
        }
    }

    public TransactionResponse withdraw(UUID userId, DepositWithdrawRequest request, String idempotencyKey) {
        String key = resolveKey(idempotencyKey, request.idempotencyKey());
        try {
            return transactionService.executeWithdrawal(userId, request, key);
        } catch (DataIntegrityViolationException ex) {
            if (key != null) {
                String hash = transactionService.buildWithdrawalPayloadHash(request.accountId(), request.amount());
                return transactionService.findIdempotentReplay(userId, key, hash).orElseThrow(() -> ex);
            }
            throw ex;
        }
    }

    public TransactionResponse transfer(UUID userId, TransferRequest request, String idempotencyKey) {
        String key = resolveKey(idempotencyKey, request.idempotencyKey());
        try {
            return transactionService.executeTransfer(userId, request, key);
        } catch (DataIntegrityViolationException ex) {
            if (key != null) {
                String hash = transactionService.buildTransferPayloadHash(userId, request);
                return transactionService.findIdempotentReplay(userId, key, hash).orElseThrow(() -> ex);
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

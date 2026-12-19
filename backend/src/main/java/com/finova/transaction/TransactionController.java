package com.finova.transaction;

import com.finova.common.ApiResponse;
import com.finova.security.FinovaUserPrincipal;
import com.finova.transaction.dto.DashboardSummaryResponse;
import com.finova.transaction.dto.DepositWithdrawRequest;
import com.finova.transaction.dto.TransactionResponse;
import com.finova.transaction.dto.TransferRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transactions")
@Tag(name = "Transactions", description = "Simulated deposits, withdrawals, ACID transfers, and history")
public class TransactionController {

    private final TransactionCoordinator transactionCoordinator;
    private final TransactionService transactionService;

    public TransactionController(
            TransactionCoordinator transactionCoordinator,
            TransactionService transactionService
    ) {
        this.transactionCoordinator = transactionCoordinator;
        this.transactionService = transactionService;
    }

    @PostMapping("/deposit")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add demo funds to an owned active bank account")
    public ApiResponse<TransactionResponse> deposit(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody DepositWithdrawRequest request
    ) {
        TransactionResponse res = transactionCoordinator.deposit(principal.getUserId(), request, idempotencyKey);
        return ApiResponse.ok(res.idempotentReplay() ? "Idempotent replay" : "Deposit completed", res);
    }

    @PostMapping("/withdraw")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Withdraw demo funds from an owned active bank account")
    public ApiResponse<TransactionResponse> withdraw(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody DepositWithdrawRequest request
    ) {
        TransactionResponse res = transactionCoordinator.withdraw(principal.getUserId(), request, idempotencyKey);
        return ApiResponse.ok(res.idempotentReplay() ? "Idempotent replay" : "Withdrawal completed", res);
    }

    @PostMapping("/transfer")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Execute an ACID double-entry transfer between bank accounts")
    public ApiResponse<TransactionResponse> transfer(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody TransferRequest request
    ) {
        TransactionResponse res = transactionCoordinator.transfer(principal.getUserId(), request, idempotencyKey);
        return ApiResponse.ok(res.idempotentReplay() ? "Idempotent replay" : "Transfer completed", res);
    }

    @GetMapping({"/me", ""})
    @Operation(summary = "Search and filter customer transactions with pagination")
    public ApiResponse<Page<TransactionResponse>> list(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @RequestParam(required = false) UUID accountId,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toDate,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ApiResponse.ok(transactionService.searchCustomerTransactions(
                principal.getUserId(), accountId, type, minAmount, maxAmount, fromDate, toDate, search, pageable));
    }

    @GetMapping("/{transactionId}")
    @Operation(summary = "Get details of an owned transaction")
    public ApiResponse<TransactionResponse> getOne(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID transactionId
    ) {
        return ApiResponse.ok(transactionService.getCustomerTransaction(principal.getUserId(), transactionId));
    }

    @GetMapping("/dashboard-summary")
    @Operation(summary = "Get customer banking dashboard metrics, accounts, and monthly charts")
    public ApiResponse<DashboardSummaryResponse> dashboardSummary(
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(transactionService.getCustomerDashboardSummary(principal.getUserId()));
    }
}

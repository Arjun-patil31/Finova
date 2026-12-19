package com.finova.account;

import com.finova.account.dto.AccountDepositWithdrawBody;
import com.finova.account.dto.BankAccountResponse;
import com.finova.account.dto.CreateAccountRequest;
import com.finova.account.dto.UpdateAccountLimitRequest;
import com.finova.common.ApiResponse;
import com.finova.security.FinovaUserPrincipal;
import com.finova.transaction.TransactionCoordinator;
import com.finova.transaction.dto.DepositWithdrawRequest;
import com.finova.transaction.dto.TransactionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/accounts")
@Tag(name = "Bank Accounts", description = "Customer bank account creation, demo deposit/withdrawal, limits & status")
public class BankAccountController {

    private final BankAccountService bankAccountService;
    private final TransactionCoordinator transactionCoordinator;

    public BankAccountController(
            BankAccountService bankAccountService,
            TransactionCoordinator transactionCoordinator
    ) {
        this.bankAccountService = bankAccountService;
        this.transactionCoordinator = transactionCoordinator;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Open a new SAVINGS or CURRENT bank account (requires VERIFIED KYC)")
    public ApiResponse<BankAccountResponse> createAccount(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @Valid @RequestBody CreateAccountRequest request
    ) {
        return ApiResponse.ok(
                "Bank account created successfully",
                bankAccountService.createAccount(principal.getUserId(), request)
        );
    }

    @GetMapping({"/me", ""})
    @Operation(summary = "List all bank accounts belonging to the authenticated customer")
    public ApiResponse<List<BankAccountResponse>> listMyAccounts(
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(bankAccountService.listCustomerAccounts(principal.getUserId()));
    }

    @GetMapping("/{accountId}")
    @Operation(summary = "Get details of a specific customer bank account")
    public ApiResponse<BankAccountResponse> getMyAccount(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID accountId
    ) {
        return ApiResponse.ok(bankAccountService.getCustomerAccount(principal.getUserId(), accountId));
    }

    @PostMapping("/{accountId}/deposit")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Simulated demo deposit into an owned active account")
    public ApiResponse<TransactionResponse> depositToAccount(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID accountId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody AccountDepositWithdrawBody body
    ) {
        DepositWithdrawRequest req = new DepositWithdrawRequest(
                accountId, body.amount(), body.description(), body.category(), body.idempotencyKey()
        );
        TransactionResponse res = transactionCoordinator.deposit(principal.getUserId(), req, idempotencyKey);
        return ApiResponse.ok(res.idempotentReplay() ? "Idempotent replay" : "Demo deposit completed", res);
    }

    @PostMapping("/{accountId}/withdraw")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Simulated demo withdrawal from an owned active account")
    public ApiResponse<TransactionResponse> withdrawFromAccount(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID accountId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody AccountDepositWithdrawBody body
    ) {
        DepositWithdrawRequest req = new DepositWithdrawRequest(
                accountId, body.amount(), body.description(), body.category(), body.idempotencyKey()
        );
        TransactionResponse res = transactionCoordinator.withdraw(principal.getUserId(), req, idempotencyKey);
        return ApiResponse.ok(res.idempotentReplay() ? "Idempotent replay" : "Demo withdrawal completed", res);
    }

    @GetMapping("/lookup")
    @Operation(summary = "Validate a destination account number before adding a beneficiary or transferring")
    public ApiResponse<Map<String, String>> lookupAccount(@RequestParam String accountNumber) {
        return ApiResponse.ok(bankAccountService.lookupActiveAccountForBeneficiary(accountNumber));
    }

    @PatchMapping("/{accountId}/limit")
    @Operation(summary = "Update daily transfer limit for a customer bank account")
    public ApiResponse<BankAccountResponse> updateLimit(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID accountId,
            @Valid @RequestBody UpdateAccountLimitRequest request
    ) {
        return ApiResponse.ok(
                "Daily transfer limit updated",
                bankAccountService.updateDailyLimit(principal.getUserId(), accountId, request)
        );
    }

    @RequestMapping(value = "/{accountId}/activate", method = {RequestMethod.POST, RequestMethod.PATCH})
    @Operation(summary = "Activate an inactive customer bank account")
    public ApiResponse<BankAccountResponse> activate(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID accountId
    ) {
        return ApiResponse.ok(
                "Account activated",
                bankAccountService.activateAccount(principal.getUserId(), accountId)
        );
    }

    @PostMapping("/{accountId}/close")
    @Operation(summary = "Close a zero-balance bank account")
    public ApiResponse<BankAccountResponse> close(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID accountId
    ) {
        return ApiResponse.ok(
                "Account closed successfully",
                bankAccountService.closeAccount(principal.getUserId(), accountId)
        );
    }
}

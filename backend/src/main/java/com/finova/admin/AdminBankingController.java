package com.finova.admin;

import com.finova.account.AccountStatus;
import com.finova.account.dto.BankAccountResponse;
import com.finova.common.ApiResponse;
import com.finova.security.FinovaUserPrincipal;
import com.finova.transaction.TransactionType;
import com.finova.transaction.dto.TransactionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Banking", description = "Administrative bank account governance and transaction oversight")
public class AdminBankingController {

    private final AdminBankingService adminBankingService;

    public AdminBankingController(AdminBankingService adminBankingService) {
        this.adminBankingService = adminBankingService;
    }

    @GetMapping("/accounts")
    @Operation(summary = "List and filter all customer bank accounts")
    public ApiResponse<Page<BankAccountResponse>> listAccounts(
            @RequestParam(required = false) AccountStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ApiResponse.ok(adminBankingService.listAccounts(status, search, pageable));
    }

    @RequestMapping(value = "/accounts/{accountId}/freeze", method = {RequestMethod.POST, RequestMethod.PATCH})
    @Operation(summary = "Freeze a customer bank account")
    public ApiResponse<BankAccountResponse> freezeAccount(
            @PathVariable UUID accountId,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(
                "Account frozen",
                adminBankingService.freezeAccount(accountId, principal.getUserId(), principal.getEmail(), reason)
        );
    }

    @RequestMapping(value = "/accounts/{accountId}/unfreeze", method = {RequestMethod.POST, RequestMethod.PATCH})
    @Operation(summary = "Unfreeze a frozen customer bank account")
    public ApiResponse<BankAccountResponse> unfreezeAccount(
            @PathVariable UUID accountId,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(
                "Account unfrozen",
                adminBankingService.unfreezeAccount(accountId, principal.getUserId(), principal.getEmail())
        );
    }

    @PostMapping("/accounts/{accountId}/close")
    @Operation(summary = "Close a zero-balance customer bank account")
    public ApiResponse<BankAccountResponse> closeAccount(
            @PathVariable UUID accountId,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(
                "Account closed",
                adminBankingService.closeAccount(accountId, principal.getUserId(), principal.getEmail())
        );
    }

    @GetMapping("/transactions")
    @Operation(summary = "List all platform transactions with filtering and pagination")
    public ApiResponse<Page<TransactionResponse>> listTransactions(
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        return ApiResponse.ok(adminBankingService.listTransactions(type, search, pageable));
    }
}

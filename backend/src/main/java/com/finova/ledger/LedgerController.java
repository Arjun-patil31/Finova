package com.finova.ledger;

import com.finova.common.ApiResponse;
import com.finova.security.FinovaUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ledger")
@Tag(name = "Ledger", description = "Immutable double-entry ledger audit queries (read-only)")
public class LedgerController {

    private final LedgerService ledgerService;

    public LedgerController(LedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }

    @GetMapping("/accounts/{accountId}")
    @Operation(summary = "View immutable ledger entries for an owned bank account")
    public ApiResponse<Page<LedgerEntryResponse>> byAccount(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID accountId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        boolean isAdmin = principal.getRoleNames().contains("ADMIN");
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(ledgerService.listAccountLedger(
                principal.getUserId(), isAdmin, accountId, PageRequest.of(Math.max(page, 0), safeSize)));
    }

    @GetMapping("/transactions/{transactionId}")
    @Operation(summary = "View balanced DEBIT/CREDIT ledger entries for a transaction")
    public ApiResponse<List<LedgerEntryResponse>> byTransaction(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID transactionId
    ) {
        boolean isAdmin = principal.getRoleNames().contains("ADMIN");
        return ApiResponse.ok(ledgerService.listEntriesForTransaction(
                principal.getUserId(), isAdmin, transactionId));
    }
}

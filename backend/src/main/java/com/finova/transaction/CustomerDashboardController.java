package com.finova.transaction;

import com.finova.common.ApiResponse;
import com.finova.security.FinovaUserPrincipal;
import com.finova.transaction.dto.DashboardSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard/customer")
@Tag(name = "Customer Dashboard", description = "PostgreSQL-backed customer banking summary and analytics")
public class CustomerDashboardController {

    private final TransactionService transactionService;

    public CustomerDashboardController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @GetMapping
    @Operation(summary = "Get customer dashboard overview, balances, accounts, and recent transactions")
    public ApiResponse<DashboardSummaryResponse> getCustomerDashboard(
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(transactionService.getCustomerDashboardSummary(principal.getUserId()));
    }

    @GetMapping("/analytics")
    @Operation(summary = "Get customer monthly income/expense and category spending analytics")
    public ApiResponse<Map<String, Object>> getCustomerAnalytics(
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        DashboardSummaryResponse summary = transactionService.getCustomerDashboardSummary(principal.getUserId());
        return ApiResponse.ok(Map.of(
                "totalIncoming", summary.totalIncoming(),
                "totalOutgoing", summary.totalOutgoing(),
                "monthlyIncome", summary.monthlyIncome(),
                "monthlyExpense", summary.monthlyExpense(),
                "monthlyChart", summary.monthlyChart(),
                "categoryBreakdown", summary.categoryBreakdown()
        ));
    }
}

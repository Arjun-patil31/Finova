package com.finova.transaction.dto;

import com.finova.account.dto.BankAccountResponse;
import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryResponse(
        BigDecimal totalBalance,
        BigDecimal savingsBalance,
        BigDecimal currentBalance,
        BigDecimal totalIncoming,
        BigDecimal totalOutgoing,
        BigDecimal monthlyIncome,
        BigDecimal monthlyExpense,
        int activeAccountCount,
        List<BankAccountResponse> accounts,
        List<TransactionResponse> recentTransactions,
        List<MonthlyFlowPoint> monthlyChart,
        List<CategorySpendPoint> categoryBreakdown
) {
    public record MonthlyFlowPoint(String month, BigDecimal income, BigDecimal expense) {
    }

    public record CategorySpendPoint(String category, BigDecimal amount) {
    }
}

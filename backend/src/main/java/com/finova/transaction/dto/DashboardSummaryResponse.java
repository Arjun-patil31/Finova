package com.finova.transaction.dto;

import com.finova.account.dto.BankAccountResponse;
import com.finova.emi.dto.LoanResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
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
        int activeLoanCount,
        BigDecimal outstandingLoanAmount,
        BigDecimal upcomingEmiAmount,
        LocalDate upcomingEmiDueDate,
        long overdueEmiCount,
        List<LoanResponse> activeLoans,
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

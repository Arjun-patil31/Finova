package com.finova.loan.dto;

import com.finova.loan.LoanApplication;
import com.finova.loan.LoanApplicationStatus;
import com.finova.loan.LoanCategory;
import com.finova.risk.RiskAssessmentResponse;
import com.finova.user.KycStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record LoanApplicationResponse(
        UUID id,
        String applicationNumber,
        UUID userId,
        String applicantName,
        String applicantEmail,
        KycStatus applicantKycStatus,
        UUID loanTypeId,
        String agreedLoanName,
        LoanCategory loanCategory,
        BigDecimal agreedInterestRate,
        UUID disbursementAccountId,
        String disbursementAccountNumber,
        BigDecimal requestedAmount,
        int tenureMonths,
        String purpose,
        String employmentType,
        String employerName,
        int employmentYears,
        BigDecimal monthlyIncome,
        BigDecimal existingMonthlyObligations,
        int simulatedCreditScore,
        LoanApplicationStatus status,
        String decisionReason,
        Instant reviewedAt,
        Instant approvedAt,
        Instant createdAt,
        RiskAssessmentResponse riskAssessment,
        List<LoanDocumentResponse> documents,
        List<LoanStatusHistoryResponse> statusHistory
) {
    public static LoanApplicationResponse from(
            LoanApplication app,
            RiskAssessmentResponse risk,
            List<LoanDocumentResponse> docs,
            List<LoanStatusHistoryResponse> history
    ) {
        return new LoanApplicationResponse(
                app.getId(),
                app.getApplicationNumber(),
                app.getUser().getId(),
                app.getUser().getFullName(),
                app.getUser().getEmail(),
                app.getUser().getKycStatus(),
                app.getLoanType().getId(),
                app.getAgreedLoanName(),
                app.getLoanType().getCategory(),
                app.getAgreedInterestRate(),
                app.getDisbursementAccount() != null ? app.getDisbursementAccount().getId() : null,
                app.getDisbursementAccount() != null ? app.getDisbursementAccount().getAccountNumber() : null,
                app.getRequestedAmount(),
                app.getTenureMonths(),
                app.getPurpose(),
                app.getEmploymentType(),
                app.getEmployerName(),
                app.getEmploymentYears(),
                app.getMonthlyIncome(),
                app.getExistingMonthlyObligations(),
                app.getSimulatedCreditScore(),
                app.getStatus(),
                app.getDecisionReason(),
                app.getReviewedAt(),
                app.getApprovedAt(),
                app.getCreatedAt(),
                risk,
                docs,
                history
        );
    }
}

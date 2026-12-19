package com.finova.emi;

import com.finova.common.ApiResponse;
import com.finova.emi.dto.AutoDebitRequest;
import com.finova.emi.dto.EarlyCloseRequest;
import com.finova.emi.dto.EarlyClosureQuoteResponse;
import com.finova.emi.dto.EmiCalculateRequest;
import com.finova.emi.dto.EmiCalculationResponse;
import com.finova.emi.dto.EmiScheduleResponse;
import com.finova.emi.dto.LoanPaymentResponse;
import com.finova.emi.dto.LoanResponse;
import com.finova.emi.dto.PayEmiRequest;
import com.finova.security.FinovaUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/emi")
@Tag(name = "EMI & Repayments", description = "EMI calculation, active loan tracking, amortization schedules, repayments & early closure")
public class EmiController {

    private final EmiCalculatorService calculatorService;
    private final LoanRepaymentService repaymentService;
    private final LoanRepaymentCoordinator repaymentCoordinator;

    public EmiController(
            EmiCalculatorService calculatorService,
            LoanRepaymentService repaymentService,
            LoanRepaymentCoordinator repaymentCoordinator
    ) {
        this.calculatorService = calculatorService;
        this.repaymentService = repaymentService;
        this.repaymentCoordinator = repaymentCoordinator;
    }

    @PostMapping("/calculate")
    @Operation(summary = "Calculate fixed-rate reducing-balance EMI and complete amortization schedule")
    public ApiResponse<EmiCalculationResponse> calculate(@Valid @RequestBody EmiCalculateRequest request) {
        return ApiResponse.ok(calculatorService.calculate(request));
    }

    @GetMapping("/loans/me")
    @Operation(summary = "List all active and closed loans for the authenticated customer")
    public ApiResponse<List<LoanResponse>> myLoans(@AuthenticationPrincipal FinovaUserPrincipal principal) {
        return ApiResponse.ok(repaymentService.listMyLoans(principal.getUserId()));
    }

    @GetMapping("/loans/{loanId}")
    @Operation(summary = "Get details of an owned loan")
    public ApiResponse<LoanResponse> getLoan(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID loanId
    ) {
        boolean isStaff = principal.getRoleNames().contains("LOAN_OFFICER")
                || principal.getRoleNames().contains("ADMIN");
        return ApiResponse.ok(repaymentService.getLoan(principal.getUserId(), isStaff, loanId));
    }

    @GetMapping("/loans/{loanId}/schedule")
    @Operation(summary = "Get amortization schedule for an authorized loan")
    public ApiResponse<List<EmiScheduleResponse>> getSchedule(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID loanId
    ) {
        boolean isStaff = principal.getRoleNames().contains("LOAN_OFFICER")
                || principal.getRoleNames().contains("ADMIN");
        return ApiResponse.ok(repaymentService.getLoanSchedule(principal.getUserId(), isStaff, loanId));
    }

    @GetMapping("/loans/{loanId}/payments")
    @Operation(summary = "List repayment history for a specific loan")
    public ApiResponse<List<LoanPaymentResponse>> loanPayments(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID loanId
    ) {
        boolean isStaff = principal.getRoleNames().contains("LOAN_OFFICER")
                || principal.getRoleNames().contains("ADMIN");
        return ApiResponse.ok(repaymentService.listLoanPayments(principal.getUserId(), isStaff, loanId));
    }

    @GetMapping("/payments/me")
    @Operation(summary = "List all loan repayments made by the authenticated customer")
    public ApiResponse<List<LoanPaymentResponse>> myPayments(@AuthenticationPrincipal FinovaUserPrincipal principal) {
        return ApiResponse.ok(repaymentService.listMyPayments(principal.getUserId()));
    }

    @PostMapping("/loans/{loanId}/pay")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Pay the next due/overdue EMI installment atomically")
    public ApiResponse<LoanPaymentResponse> payEmi(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID loanId,
            @Valid @RequestBody PayEmiRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey
    ) {
        LoanPaymentResponse res = repaymentCoordinator.payEmi(principal.getUserId(), loanId, request, idempotencyKey);
        return ApiResponse.ok(
                res.idempotentReplay() ? "Idempotent EMI repayment replayed" : "EMI payment processed successfully",
                res
        );
    }

    @PatchMapping("/loans/{loanId}/auto-debit")
    @Operation(summary = "Enable or disable automatic EMI deduction with customer consent")
    public ApiResponse<LoanResponse> updateAutoDebit(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID loanId,
            @RequestBody AutoDebitRequest request
    ) {
        return ApiResponse.ok(
                "Auto-debit preferences updated",
                repaymentService.updateAutoDebit(principal.getUserId(), loanId, request)
        );
    }

    @GetMapping("/loans/{loanId}/early-closure-quote")
    @Operation(summary = "Preview early loan closure payoff amount and future interest savings")
    public ApiResponse<EarlyClosureQuoteResponse> earlyClosureQuote(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID loanId
    ) {
        return ApiResponse.ok(repaymentService.getEarlyClosureQuote(principal.getUserId(), loanId));
    }

    @PostMapping("/loans/{loanId}/early-close")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Execute early loan closure and close the loan atomically")
    public ApiResponse<LoanPaymentResponse> earlyClose(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID loanId,
            @Valid @RequestBody EarlyCloseRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey
    ) {
        LoanPaymentResponse res = repaymentCoordinator.earlyClose(principal.getUserId(), loanId, request, idempotencyKey);
        return ApiResponse.ok(
                res.idempotentReplay() ? "Idempotent loan closure replayed" : "Loan settled and closed early",
                res
        );
    }
}

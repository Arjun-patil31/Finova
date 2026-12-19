package com.finova.loan;

import com.finova.common.ApiResponse;
import com.finova.loan.dto.LoanApplicationResponse;
import com.finova.loan.dto.OfficerDecisionRequest;
import com.finova.security.FinovaUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/officer")
@PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
@Tag(name = "Loan Officer", description = "Loan officer underwriting, risk evaluation, and approval endpoints")
public class OfficerController {

    private final LoanApplicationService loanApplicationService;

    public OfficerController(LoanApplicationService loanApplicationService) {
        this.loanApplicationService = loanApplicationService;
    }

    @GetMapping("/overview")
    @Operation(summary = "Get loan officer queue and risk pool statistics")
    public ApiResponse<Map<String, Object>> overview() {
        return ApiResponse.ok(loanApplicationService.getOfficerOverview());
    }

    @GetMapping("/applications")
    @Operation(summary = "List loan applications for underwriting review")
    public ApiResponse<Page<LoanApplicationResponse>> listApplications(
            @RequestParam(required = false) LoanApplicationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(loanApplicationService.listApplicationsForStaff(
                status, PageRequest.of(Math.max(page, 0), safeSize)));
    }

    @GetMapping("/applications/{applicationId}")
    @Operation(summary = "Inspect full application details, documents, risk score, and status history")
    public ApiResponse<LoanApplicationResponse> getApplication(@PathVariable UUID applicationId) {
        return ApiResponse.ok(loanApplicationService.getApplicationForStaff(applicationId));
    }

    @PostMapping("/applications/{applicationId}/verify")
    @Operation(summary = "Mark a PENDING or DOCUMENTS_REQUIRED application as VERIFIED")
    public ApiResponse<LoanApplicationResponse> verify(
            @PathVariable UUID applicationId,
            @RequestBody(required = false) OfficerDecisionRequest request,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        String notes = request != null ? request.reason() : null;
        return ApiResponse.ok(
                "Loan application verified",
                loanApplicationService.verifyApplication(applicationId, principal.getUserId(), principal.getEmail(), notes)
        );
    }

    @PostMapping("/applications/{applicationId}/request-documents")
    @Operation(summary = "Request additional documents from the applicant")
    public ApiResponse<LoanApplicationResponse> requestDocuments(
            @PathVariable UUID applicationId,
            @Valid @RequestBody OfficerDecisionRequest request,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(
                "Additional documents requested",
                loanApplicationService.requestAdditionalDocuments(
                        applicationId, principal.getUserId(), principal.getEmail(), request.reason())
        );
    }

    @PostMapping("/applications/{applicationId}/recalculate-risk")
    @Operation(summary = "Recalculate credit risk score for an application")
    public ApiResponse<LoanApplicationResponse> recalculateRisk(
            @PathVariable UUID applicationId,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(
                "Credit risk score recalculated",
                loanApplicationService.recalculateRisk(applicationId, principal.getUserId(), principal.getEmail())
        );
    }

    @PostMapping("/applications/{applicationId}/approve")
    @Operation(summary = "Approve a VERIFIED loan application")
    public ApiResponse<LoanApplicationResponse> approve(
            @PathVariable UUID applicationId,
            @RequestBody(required = false) OfficerDecisionRequest request,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        String notes = request != null ? request.reason() : null;
        return ApiResponse.ok(
                "Loan application approved",
                loanApplicationService.approveApplication(applicationId, principal.getUserId(), principal.getEmail(), notes)
        );
    }

    @PostMapping("/applications/{applicationId}/reject")
    @Operation(summary = "Reject a loan application with mandatory reason")
    public ApiResponse<LoanApplicationResponse> reject(
            @PathVariable UUID applicationId,
            @Valid @RequestBody OfficerDecisionRequest request,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(
                "Loan application rejected",
                loanApplicationService.rejectApplication(
                        applicationId, principal.getUserId(), principal.getEmail(), request.reason())
        );
    }
}

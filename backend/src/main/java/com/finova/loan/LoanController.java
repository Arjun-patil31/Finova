package com.finova.loan;

import com.finova.common.ApiResponse;
import com.finova.loan.dto.EligibilityCheckRequest;
import com.finova.loan.dto.LoanApplicationResponse;
import com.finova.loan.dto.LoanDocumentResponse;
import com.finova.loan.dto.LoanProductResponse;
import com.finova.loan.dto.SubmitLoanApplicationRequest;
import com.finova.risk.RiskEvaluationResult;
import com.finova.security.FinovaUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/loans")
@Tag(name = "Loans", description = "Loan products, indicative eligibility, applications & supporting documents")
public class LoanController {

    private final LoanProductService loanProductService;
    private final LoanApplicationService loanApplicationService;

    public LoanController(
            LoanProductService loanProductService,
            LoanApplicationService loanApplicationService
    ) {
        this.loanProductService = loanProductService;
        this.loanApplicationService = loanApplicationService;
    }

    @GetMapping("/products")
    @Operation(summary = "Browse active simulated loan products")
    public ApiResponse<List<LoanProductResponse>> products() {
        return ApiResponse.ok(loanProductService.listActiveProducts());
    }

    @PostMapping("/eligibility-check")
    @Operation(summary = "Check indicative loan eligibility and credit risk score (demonstration model)")
    public ApiResponse<RiskEvaluationResult> checkEligibility(@Valid @RequestBody EligibilityCheckRequest request) {
        return ApiResponse.ok(loanApplicationService.checkIndicativeEligibility(request));
    }

    @PostMapping("/applications")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Submit a new loan application")
    public ApiResponse<LoanApplicationResponse> submit(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @Valid @RequestBody SubmitLoanApplicationRequest request
    ) {
        return ApiResponse.ok(
                "Loan application submitted successfully",
                loanApplicationService.submitApplication(principal.getUserId(), request)
        );
    }

    @GetMapping("/applications/me")
    @Operation(summary = "List all loan applications belonging to the authenticated customer")
    public ApiResponse<List<LoanApplicationResponse>> myApplications(
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(loanApplicationService.listMyApplications(principal.getUserId()));
    }

    @GetMapping("/applications/{applicationId}")
    @Operation(summary = "Get details, risk assessment, documents, and status history for an owned application")
    public ApiResponse<LoanApplicationResponse> getMyApplication(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID applicationId
    ) {
        return ApiResponse.ok(loanApplicationService.getMyApplication(principal.getUserId(), applicationId));
    }

    @PostMapping(value = "/applications/{applicationId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload a supporting document for an owned loan application (PDF, JPG, PNG; max 5MB)")
    public ApiResponse<LoanDocumentResponse> uploadDocument(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID applicationId,
            @RequestParam(defaultValue = "INCOME_PROOF") String documentType,
            @RequestParam("file") MultipartFile file
    ) {
        return ApiResponse.ok(
                "Supporting document uploaded",
                loanApplicationService.uploadSupportingDocument(principal.getUserId(), applicationId, documentType, file)
        );
    }

    @GetMapping("/documents/{documentId}/file")
    @Operation(summary = "Download or preview an authorized loan supporting document")
    public ResponseEntity<Resource> downloadDocument(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID documentId
    ) {
        boolean isStaff = principal.getRoleNames().contains("LOAN_OFFICER")
                || principal.getRoleNames().contains("ADMIN");
        LoanApplicationService.LoadedLoanFile loaded =
                loanApplicationService.loadDocumentFile(documentId, principal.getUserId(), isStaff);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(loaded.contentType()))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(loaded.originalFilename()).build().toString()
                )
                .body(loaded.resource());
    }

    @PostMapping("/applications/{applicationId}/cancel")
    @Operation(summary = "Cancel a PENDING or DOCUMENTS_REQUIRED loan application")
    public ApiResponse<LoanApplicationResponse> cancel(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID applicationId
    ) {
        return ApiResponse.ok(
                "Loan application cancelled",
                loanApplicationService.cancelMyApplication(principal.getUserId(), applicationId)
        );
    }
}

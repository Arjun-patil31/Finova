package com.finova.kyc;

import com.finova.common.ApiResponse;
import com.finova.security.FinovaUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
@RequestMapping("/api/officer/kyc")
@PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
@Tag(name = "Officer KYC Review", description = "Loan officer & admin KYC verification and rejection")
public class OfficerKycController {

    private final KycService kycService;

    public OfficerKycController(KycService kycService) {
        this.kycService = kycService;
    }

    @GetMapping
    @Operation(summary = "List KYC submissions optionally filtered by document status")
    public ApiResponse<Page<KycDocumentResponse>> list(
            @RequestParam(required = false) KycDocumentStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(kycService.listForOfficer(status, PageRequest.of(Math.max(page, 0), safeSize)));
    }

    @PostMapping("/{documentId}/verify")
    @Operation(summary = "Approve and verify a customer KYC document")
    public ApiResponse<KycDocumentResponse> verify(
            @PathVariable UUID documentId,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(
                "KYC document verified",
                kycService.verifyDocument(documentId, principal.getUserId(), principal.getEmail())
        );
    }

    @PostMapping("/{documentId}/reject")
    @Operation(summary = "Reject a customer KYC document with a mandatory reason")
    public ApiResponse<KycDocumentResponse> reject(
            @PathVariable UUID documentId,
            @Valid @RequestBody KycRejectRequest request,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(
                "KYC document rejected",
                kycService.rejectDocument(documentId, principal.getUserId(), principal.getEmail(), request.reason())
        );
    }
}

package com.finova.kyc;

import com.finova.common.ApiResponse;
import com.finova.security.FinovaUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/kyc")
@Tag(name = "KYC Verification", description = "Customer sample KYC document upload and status tracking")
public class KycController {

    private final KycService kycService;

    public KycController(KycService kycService) {
        this.kycService = kycService;
    }

    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload a fictional KYC verification document (PDF, JPG, PNG; max 5MB)")
    public ApiResponse<KycDocumentResponse> upload(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @RequestParam KycDocumentCategory category,
            @RequestParam(required = false) String documentNumberMasked,
            @RequestParam("file") MultipartFile file
    ) {
        return ApiResponse.ok(
                "KYC document uploaded for verification",
                kycService.uploadDocument(principal.getUserId(), category, documentNumberMasked, file)
        );
    }

    @GetMapping("/documents/me")
    @Operation(summary = "List KYC documents submitted by the authenticated customer")
    public ApiResponse<List<KycDocumentResponse>> myDocuments(
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(kycService.listMyDocuments(principal.getUserId()));
    }

    @GetMapping("/documents/{documentId}/file")
    @Operation(summary = "Preview or download an authorized KYC document")
    public ResponseEntity<Resource> downloadDocument(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID documentId
    ) {
        boolean isStaff = principal.getRoleNames().contains("LOAN_OFFICER")
                || principal.getRoleNames().contains("ADMIN");
        KycService.LoadedKycFile loaded = kycService.loadDocumentFile(documentId, principal.getUserId(), isStaff);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(loaded.contentType()))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(loaded.originalFilename()).build().toString()
                )
                .body(loaded.resource());
    }
}

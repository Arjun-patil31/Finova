package com.finova.beneficiary;

import com.finova.beneficiary.dto.BeneficiaryResponse;
import com.finova.beneficiary.dto.CreateBeneficiaryRequest;
import com.finova.common.ApiResponse;
import com.finova.security.FinovaUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/beneficiaries")
@Tag(name = "Beneficiaries", description = "Saved transfer recipients and recent recipient lookups")
public class BeneficiaryController {

    private final BeneficiaryService beneficiaryService;

    public BeneficiaryController(BeneficiaryService beneficiaryService) {
        this.beneficiaryService = beneficiaryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Validate and save a beneficiary account")
    public ApiResponse<BeneficiaryResponse> add(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @Valid @RequestBody CreateBeneficiaryRequest request
    ) {
        return ApiResponse.ok(
                "Beneficiary saved successfully",
                beneficiaryService.addBeneficiary(principal.getUserId(), request)
        );
    }

    @GetMapping
    @Operation(summary = "List or search saved beneficiaries for the authenticated customer")
    public ApiResponse<List<BeneficiaryResponse>> list(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @RequestParam(required = false) String search
    ) {
        return ApiResponse.ok(beneficiaryService.listBeneficiaries(principal.getUserId(), search));
    }

    @GetMapping("/recent")
    @Operation(summary = "Get recent transfer recipients")
    public ApiResponse<List<Map<String, String>>> recent(@AuthenticationPrincipal FinovaUserPrincipal principal) {
        return ApiResponse.ok(beneficiaryService.listRecentRecipients(principal.getUserId()));
    }

    @DeleteMapping("/{beneficiaryId}")
    @Operation(summary = "Remove a saved beneficiary")
    public ApiResponse<Void> remove(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID beneficiaryId
    ) {
        beneficiaryService.deleteBeneficiary(principal.getUserId(), beneficiaryId);
        return ApiResponse.ok("Beneficiary removed");
    }
}

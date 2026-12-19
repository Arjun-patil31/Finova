package com.finova.loan;

import com.finova.common.ApiResponse;
import com.finova.loan.dto.LoanApplicationResponse;
import com.finova.loan.dto.LoanProductResponse;
import com.finova.loan.dto.SaveLoanProductRequest;
import com.finova.security.FinovaUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Loan Governance", description = "Manage loan products, interest rates, and monitor loan applications")
public class AdminLoanController {

    private final LoanProductService loanProductService;
    private final LoanApplicationService loanApplicationService;

    public AdminLoanController(
            LoanProductService loanProductService,
            LoanApplicationService loanApplicationService
    ) {
        this.loanProductService = loanProductService;
        this.loanApplicationService = loanApplicationService;
    }

    @GetMapping("/loan-products")
    @Operation(summary = "List all loan products including inactive ones")
    public ApiResponse<List<LoanProductResponse>> listAllProducts() {
        return ApiResponse.ok(loanProductService.listAllProductsForAdmin());
    }

    @PostMapping("/loan-products")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new loan product")
    public ApiResponse<LoanProductResponse> createProduct(
            @Valid @RequestBody SaveLoanProductRequest request,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(
                "Loan product created",
                loanProductService.createProduct(request, principal.getUserId(), principal.getEmail())
        );
    }

    @PutMapping("/loan-products/{productId}")
    @Operation(summary = "Update a loan product configuration and interest rate")
    public ApiResponse<LoanProductResponse> updateProduct(
            @PathVariable UUID productId,
            @Valid @RequestBody SaveLoanProductRequest request,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(
                "Loan product updated",
                loanProductService.updateProduct(productId, request, principal.getUserId(), principal.getEmail())
        );
    }

    @PatchMapping("/loan-products/{productId}/status")
    @Operation(summary = "Activate or deactivate a loan product")
    public ApiResponse<LoanProductResponse> toggleProductStatus(
            @PathVariable UUID productId,
            @RequestParam boolean active,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(
                "Loan product status updated",
                loanProductService.toggleStatus(productId, active, principal.getUserId(), principal.getEmail())
        );
    }

    @GetMapping("/applications")
    @Operation(summary = "View all loan applications across statuses")
    public ApiResponse<Page<LoanApplicationResponse>> listApplications(
            @RequestParam(required = false) LoanApplicationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(loanApplicationService.listApplicationsForStaff(
                status, PageRequest.of(Math.max(page, 0), safeSize)));
    }
}

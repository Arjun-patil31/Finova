package com.finova.common;

import com.finova.loan.LoanProductService;
import com.finova.loan.dto.LoanProductResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
@Tag(name = "Public", description = "Public platform metadata and active loan product catalog")
public class PublicController {

    private final LoanProductService loanProductService;

    public PublicController(LoanProductService loanProductService) {
        this.loanProductService = loanProductService;
    }

    @GetMapping("/status")
    @Operation(summary = "Get public platform status")
    public ApiResponse<Map<String, Object>> status() {
        return ApiResponse.ok(Map.of(
                "name", "Finova Digital Banking & Loan Management System",
                "mode", "SIMULATED_DEMONSTRATION",
                "timestamp", Instant.now()
        ));
    }

    @GetMapping("/loan-products")
    @Operation(summary = "List active loan products for public catalog")
    public ApiResponse<List<LoanProductResponse>> loanProducts() {
        return ApiResponse.ok(loanProductService.listActiveProducts());
    }
}

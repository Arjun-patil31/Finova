package com.finova.common;

import com.finova.loan.LoanProductService;
import com.finova.loan.dto.LoanProductResponse;
import com.finova.support.SupportService;
import com.finova.support.dto.SupportDtos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
@Tag(name = "Public", description = "Public platform metadata, loan catalog & AI FAQ assistant")
public class PublicController {

    private final LoanProductService loanProductService;
    private final SupportService supportService;

    public PublicController(LoanProductService loanProductService, SupportService supportService) {
        this.loanProductService = loanProductService;
        this.supportService = supportService;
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

    @PostMapping("/assistant")
    @Operation(summary = "Query the public AI banking guide assistant (no customer account access)")
    public ApiResponse<SupportDtos.FaqAnswerResponse> assistant(@Valid @RequestBody SupportDtos.FaqQueryRequest request) {
        return ApiResponse.ok(supportService.answerFaq(request.question()));
    }
}

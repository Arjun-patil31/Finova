package com.finova.loan;

import com.finova.common.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/officer")
@PreAuthorize("hasAnyRole('LOAN_OFFICER', 'ADMIN')")
@Tag(name = "Loan Officer", description = "Loan officer underwriting and KYC review endpoints")
public class OfficerController {

    @GetMapping("/overview")
    @Operation(summary = "Get loan officer queue overview")
    public ApiResponse<Map<String, Object>> overview() {
        return ApiResponse.ok(Map.of(
                "pendingApplications", 0,
                "awaitingVerification", 0,
                "approvedLoans", 0,
                "rejectedLoans", 0,
                "highRiskApplications", 0
        ));
    }
}

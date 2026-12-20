package com.finova.fraud;

import com.finova.common.ApiResponse;
import com.finova.fraud.dto.FraudAlertResponse;
import com.finova.fraud.dto.ResolveFraudAlertRequest;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/fraud")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Fraud Detection", description = "Rule-based suspicious transaction & security alert review")
public class FraudController {

    private final FraudDetectionService fraudDetectionService;

    public FraudController(FraudDetectionService fraudDetectionService) {
        this.fraudDetectionService = fraudDetectionService;
    }

    @GetMapping("/alerts")
    @Operation(summary = "List and filter rule-based fraud alerts")
    public ApiResponse<Page<FraudAlertResponse>> listAlerts(
            @RequestParam(required = false) FraudAlertStatus status,
            @RequestParam(required = false) FraudSeverity severity,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(fraudDetectionService.listAlerts(
                status, severity, PageRequest.of(Math.max(page, 0), safeSize)));
    }

    @PatchMapping("/alerts/{alertId}/resolve")
    @Operation(summary = "Review and resolve a fraud alert (suspicious vs confirmed fraud)")
    public ApiResponse<FraudAlertResponse> resolve(
            @PathVariable UUID alertId,
            @Valid @RequestBody ResolveFraudAlertRequest request,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(
                "Fraud alert updated",
                fraudDetectionService.resolveAlert(alertId, principal.getUserId(), principal.getEmail(), request)
        );
    }
}

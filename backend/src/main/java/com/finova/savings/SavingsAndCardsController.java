package com.finova.savings;

import com.finova.common.ApiResponse;
import com.finova.savings.dto.SavingsDtos;
import com.finova.security.FinovaUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Goals, Fixed Deposits & Cards", description = "Simulated savings goals, fixed deposits & virtual debit card controls")
public class SavingsAndCardsController {

    private final SavingsAndCardsService service;

    public SavingsAndCardsController(SavingsAndCardsService service) {
        this.service = service;
    }

    @PostMapping("/api/goals")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a savings goal")
    public ApiResponse<SavingsDtos.SavingsGoalResponse> createGoal(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @Valid @RequestBody SavingsDtos.CreateGoalRequest request
    ) {
        return ApiResponse.ok("Savings goal created", service.createGoal(principal.getUserId(), request));
    }

    @GetMapping("/api/goals/me")
    @Operation(summary = "List customer savings goals")
    public ApiResponse<List<SavingsDtos.SavingsGoalResponse>> myGoals(
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(service.listGoals(principal.getUserId()));
    }

    @PostMapping("/api/goals/{goalId}/contribute")
    @Operation(summary = "Contribute simulated funds from an active bank account to a savings goal")
    public ApiResponse<SavingsDtos.SavingsGoalResponse> contribute(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID goalId,
            @Valid @RequestBody SavingsDtos.ContributeGoalRequest request
    ) {
        return ApiResponse.ok("Contribution added to savings goal", service.contributeToGoal(principal.getUserId(), goalId, request));
    }

    @PostMapping("/api/goals/{goalId}/redeem")
    @Operation(summary = "Redeem saved goal funds back into an active bank account")
    public ApiResponse<SavingsDtos.SavingsGoalResponse> redeemGoal(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID goalId,
            @RequestParam(required = false) UUID accountId
    ) {
        return ApiResponse.ok("Savings goal funds redeemed", service.redeemGoal(principal.getUserId(), goalId, accountId));
    }

    @PostMapping("/api/fixed-deposits")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Open a simulated Fixed Deposit from an active bank account")
    public ApiResponse<SavingsDtos.FixedDepositResponse> openFd(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @Valid @RequestBody SavingsDtos.OpenFixedDepositRequest request
    ) {
        return ApiResponse.ok("Fixed deposit booked", service.openFixedDeposit(principal.getUserId(), request));
    }

    @GetMapping("/api/fixed-deposits/me")
    @Operation(summary = "List customer simulated fixed deposits")
    public ApiResponse<List<SavingsDtos.FixedDepositResponse>> myFds(
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(service.listFixedDeposits(principal.getUserId()));
    }

    @PostMapping("/api/fixed-deposits/{fdId}/liquidate")
    @Operation(summary = "Close or mature a simulated Fixed Deposit back to source account")
    public ApiResponse<SavingsDtos.FixedDepositResponse> liquidateFd(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID fdId
    ) {
        return ApiResponse.ok("Fixed deposit liquidated", service.liquidateFixedDeposit(principal.getUserId(), fdId));
    }

    @PostMapping("/api/cards/issue")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Issue a simulated virtual debit card control profile for an active account")
    public ApiResponse<SavingsDtos.VirtualCardResponse> issueCard(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @Valid @RequestBody SavingsDtos.IssueVirtualCardRequest request
    ) {
        return ApiResponse.ok("Virtual debit card ready", service.issueVirtualCard(principal.getUserId(), request.accountId()));
    }

    @GetMapping("/api/cards/me")
    @Operation(summary = "List simulated virtual debit cards belonging to the customer")
    public ApiResponse<List<SavingsDtos.VirtualCardResponse>> myCards(
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(service.listVirtualCards(principal.getUserId()));
    }

    @PatchMapping("/api/cards/{cardId}/controls")
    @Operation(summary = "Update virtual debit card channel controls, freeze status, or daily limit")
    public ApiResponse<SavingsDtos.VirtualCardResponse> updateCard(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID cardId,
            @Valid @RequestBody SavingsDtos.UpdateVirtualCardRequest request
    ) {
        return ApiResponse.ok("Virtual card controls updated", service.updateCardControls(principal.getUserId(), cardId, request));
    }
}

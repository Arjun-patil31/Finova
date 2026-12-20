package com.finova.support;

import com.finova.common.ApiResponse;
import com.finova.security.FinovaUserPrincipal;
import com.finova.support.dto.SupportDtos;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Support & FAQ", description = "Customer support tickets, administrative ticket resolution & rule-based FAQ assistant")
public class SupportController {

    private final SupportService supportService;

    public SupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @PostMapping("/api/support/tickets")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a customer support ticket")
    public ApiResponse<SupportDtos.SupportTicketResponse> createTicket(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @Valid @RequestBody SupportDtos.CreateTicketRequest request
    ) {
        return ApiResponse.ok("Support ticket created", supportService.createTicket(principal.getUserId(), request));
    }

    @GetMapping("/api/support/tickets/me")
    @Operation(summary = "List support tickets belonging to the authenticated user")
    public ApiResponse<List<SupportDtos.SupportTicketResponse>> myTickets(
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(supportService.listMyTickets(principal.getUserId()));
    }

    @PostMapping("/api/support/faq")
    @Operation(summary = "Query the rule-based Finova banking FAQ assistant (no account data access)")
    public ApiResponse<SupportDtos.FaqAnswerResponse> askFaq(
            @Valid @RequestBody SupportDtos.FaqQueryRequest request
    ) {
        return ApiResponse.ok(supportService.answerFaq(request.question()));
    }

    @GetMapping("/api/admin/support/tickets")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List all customer support tickets for administrators")
    public ApiResponse<Page<SupportDtos.SupportTicketResponse>> adminListTickets(
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(supportService.listAllTickets(status, PageRequest.of(Math.max(page, 0), safeSize)));
    }

    @PatchMapping("/api/admin/support/tickets/{ticketId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update status and respond to a customer support ticket")
    public ApiResponse<SupportDtos.SupportTicketResponse> adminRespond(
            @PathVariable UUID ticketId,
            @Valid @RequestBody SupportDtos.AdminRespondTicketRequest request,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(
                "Support ticket updated",
                supportService.respondToTicket(ticketId, principal.getUserId(), principal.getEmail(), request)
        );
    }
}

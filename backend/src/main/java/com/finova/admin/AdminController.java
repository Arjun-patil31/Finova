package com.finova.admin;

import com.finova.audit.AuditLog;
import com.finova.audit.AuditOutcome;
import com.finova.common.ApiResponse;
import com.finova.security.FinovaUserPrincipal;
import com.finova.user.RoleName;
import com.finova.user.UserProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin", description = "Administrative user, role, and audit log operations")
public class AdminController {

    private final AdminUserService adminUserService;

    public AdminController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping("/overview")
    @Operation(summary = "Get administrative user overview counts")
    public ApiResponse<Map<String, Object>> overview() {
        return ApiResponse.ok(adminUserService.getSystemOverview());
    }

    @GetMapping("/users")
    @Operation(summary = "List and filter users by role or search text")
    public ApiResponse<Page<UserProfileResponse>> listUsers(
            @RequestParam(required = false) RoleName role,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(adminUserService.listUsers(
                role, search, PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt"))));
    }

    @PostMapping("/staff")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new LOAN_OFFICER or ADMIN account")
    public ApiResponse<UserProfileResponse> createStaff(
            @Valid @RequestBody CreateStaffRequest request,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(
                "Staff account created successfully",
                adminUserService.createStaffAccount(request, principal.getUserId(), principal.getEmail())
        );
    }

    @PatchMapping("/users/{userId}/status")
    @Operation(summary = "Activate or deactivate a user account")
    public ApiResponse<UserProfileResponse> updateUserStatus(
            @PathVariable UUID userId,
            @RequestParam boolean active,
            @AuthenticationPrincipal FinovaUserPrincipal principal
    ) {
        return ApiResponse.ok(
                "User status updated",
                adminUserService.updateActiveStatus(userId, active, principal.getUserId(), principal.getEmail())
        );
    }

    @GetMapping("/audit-logs")
    @Operation(summary = "View paginated audit logs with optional outcome or text search filter")
    public ApiResponse<Page<AuditLog>> auditLogs(
            @RequestParam(required = false) AuditOutcome outcome,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(adminUserService.listAuditLogs(outcome, search, PageRequest.of(Math.max(page, 0), safeSize)));
    }
}

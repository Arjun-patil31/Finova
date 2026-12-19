package com.finova.notification;

import com.finova.common.ApiResponse;
import com.finova.security.FinovaUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "In-app notification history and unread counters")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @Operation(summary = "Get paginated notifications for the authenticated user")
    public ApiResponse<Page<NotificationResponse>> list(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(notificationService.listUserNotifications(
                principal.getUserId(), PageRequest.of(Math.max(page, 0), safeSize)));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Get unread notification count")
    public ApiResponse<Map<String, Long>> unreadCount(@AuthenticationPrincipal FinovaUserPrincipal principal) {
        return ApiResponse.ok(Map.of("unreadCount", notificationService.getUnreadCount(principal.getUserId())));
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Mark a notification as read")
    public ApiResponse<NotificationResponse> markRead(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID id
    ) {
        return ApiResponse.ok(notificationService.markAsRead(principal.getUserId(), id));
    }

    @PatchMapping("/read-all")
    @Operation(summary = "Mark all notifications as read")
    public ApiResponse<Map<String, Integer>> markAllRead(@AuthenticationPrincipal FinovaUserPrincipal principal) {
        int updated = notificationService.markAllAsRead(principal.getUserId());
        return ApiResponse.ok("All notifications marked as read", Map.of("updated", updated));
    }
}

package com.finova.user;

import com.finova.common.ApiResponse;
import com.finova.security.FinovaUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users", description = "Current user profile and preference management")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    @Operation(summary = "Get current authenticated user's profile")
    public ApiResponse<UserProfileResponse> getMe(@AuthenticationPrincipal FinovaUserPrincipal principal) {
        return ApiResponse.ok(userService.getCurrentProfile(principal.getUserId()));
    }

    @PutMapping("/me")
    @Operation(summary = "Update current authenticated user's profile and preferences")
    public ApiResponse<UserProfileResponse> updateMe(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return ApiResponse.ok("Profile updated successfully", userService.updateProfile(principal.getUserId(), request));
    }
}

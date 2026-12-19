package com.finova.auth;

import com.finova.auth.dto.AuthResponse;
import com.finova.auth.dto.ChangePasswordRequest;
import com.finova.auth.dto.ForgotPasswordRequest;
import com.finova.auth.dto.LoginRequest;
import com.finova.auth.dto.LogoutRequest;
import com.finova.auth.dto.RefreshTokenRequest;
import com.finova.auth.dto.RegisterRequest;
import com.finova.auth.dto.RegisterResponse;
import com.finova.auth.dto.ResetPasswordRequest;
import com.finova.auth.dto.VerifyEmailRequest;
import com.finova.common.ApiResponse;
import com.finova.security.FinovaUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Registration, login, token refresh, logout, password & email verification")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new customer account (CUSTOMER role only)")
    public ApiResponse<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest
    ) {
        RegisterResponse data = authService.register(request, extractClientIp(httpRequest));
        return ApiResponse.ok("Registration successful. Please verify your email.", data);
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and obtain JWT access & refresh tokens")
    public ApiResponse<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest
    ) {
        AuthResponse data = authService.login(request, extractClientIp(httpRequest));
        return ApiResponse.ok("Login successful", data);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token and issue a new access token")
    public ApiResponse<AuthResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest request,
            HttpServletRequest httpRequest
    ) {
        return ApiResponse.ok("Token refreshed", authService.refresh(request, extractClientIp(httpRequest)));
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke refresh token and log out")
    public ApiResponse<Void> logout(
            @RequestBody(required = false) LogoutRequest request,
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        authService.logout(request, principal, extractClientIp(httpRequest));
        return ApiResponse.ok("Logged out successfully");
    }

    @PostMapping("/change-password")
    @Operation(summary = "Change authenticated user's password")
    public ApiResponse<Void> changePassword(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest httpRequest
    ) {
        authService.changePassword(principal.getUserId(), request, extractClientIp(httpRequest));
        return ApiResponse.ok("Password changed successfully. Please sign in again.");
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request a password reset email")
    public ApiResponse<Void> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest httpRequest
    ) {
        authService.forgotPassword(request, extractClientIp(httpRequest));
        return ApiResponse.ok("If an account exists for that email, a password reset link has been sent.");
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password using a valid reset token")
    public ApiResponse<Void> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request,
            HttpServletRequest httpRequest
    ) {
        authService.resetPassword(request, extractClientIp(httpRequest));
        return ApiResponse.ok("Password reset successful. You can now sign in.");
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Verify customer email address")
    public ApiResponse<Void> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request,
            HttpServletRequest httpRequest
    ) {
        authService.verifyEmail(request, extractClientIp(httpRequest));
        return ApiResponse.ok("Email verified successfully.");
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}

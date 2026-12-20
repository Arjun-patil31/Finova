package com.finova.auth;

import com.finova.audit.AuditOutcome;
import com.finova.audit.AuditService;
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
import com.finova.common.TokenUtils;
import com.finova.exception.BadRequestException;
import com.finova.exception.ConflictException;
import com.finova.exception.ResourceNotFoundException;
import com.finova.exception.UnauthorizedException;
import com.finova.fraud.FraudDetectionService;
import com.finova.notification.NotificationService;
import com.finova.security.FinovaUserPrincipal;
import com.finova.security.JwtService;
import com.finova.security.LoginRateLimiter;
import com.finova.user.Role;
import com.finova.user.RoleName;
import com.finova.user.RoleRepository;
import com.finova.user.User;
import com.finova.user.UserProfileResponse;
import com.finova.user.UserRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginRateLimiter loginRateLimiter;
    private final AuditService auditService;
    private final NotificationService notificationService;
    private final long refreshExpirationMs;
    private final int maxFailedLoginAttempts;
    private final int accountLockDurationMinutes;
    private final String frontendUrl;
    private FraudDetectionService fraudDetectionService;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            EmailVerificationTokenRepository emailVerificationTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            LoginRateLimiter loginRateLimiter,
            AuditService auditService,
            NotificationService notificationService,
            @Value("${finova.jwt.refresh-expiration-ms:604800000}") long refreshExpirationMs,
            @Value("${finova.security.max-failed-login-attempts:5}") int maxFailedLoginAttempts,
            @Value("${finova.security.account-lock-duration-minutes:15}") int accountLockDurationMinutes,
            @Value("${finova.cors.allowed-origins:http://localhost:5173}") String frontendUrl
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailVerificationTokenRepository = emailVerificationTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.loginRateLimiter = loginRateLimiter;
        this.auditService = auditService;
        this.notificationService = notificationService;
        this.refreshExpirationMs = refreshExpirationMs;
        this.maxFailedLoginAttempts = maxFailedLoginAttempts;
        this.accountLockDurationMinutes = accountLockDurationMinutes;
        this.frontendUrl = frontendUrl.split(",")[0].trim();
    }

    @Autowired(required = false)
    public void setFraudDetectionService(FraudDetectionService fraudDetectionService) {
        this.fraudDetectionService = fraudDetectionService;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request, String ipAddress) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists.");
        }

        // Public registration always creates CUSTOMER accounts only.
        Role customerRole = roleRepository.findByName(RoleName.CUSTOMER)
                .orElseThrow(() -> new IllegalStateException("CUSTOMER role not initialized"));

        User user = new User();
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        user.setEmail(normalizedEmail);
        user.setPhone(request.phone().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setActive(true);
        user.setEmailVerified(false);
        user.getRoles().add(customerRole);

        User saved = userRepository.save(user);

        String rawVerificationToken = TokenUtils.generateSecureToken();
        EmailVerificationToken verificationToken = new EmailVerificationToken();
        verificationToken.setUserId(saved.getId());
        verificationToken.setTokenHash(TokenUtils.sha256Hex(rawVerificationToken));
        verificationToken.setExpiresAt(Instant.now().plus(24, ChronoUnit.HOURS));
        emailVerificationTokenRepository.save(verificationToken);

        notificationService.createNotification(
                saved.getId(),
                "Welcome to Finova",
                "Your Finova customer account has been created. Complete KYC verification to open bank accounts.",
                "ACCOUNT"
        );

        String verifyUrl = frontendUrl + "/verify-email?token=" + rawVerificationToken;
        notificationService.sendEmailSafely(
                saved.getEmail(),
                "Verify your Finova email address",
                "Welcome to Finova! Please verify your email using this link: " + verifyUrl
        );

        auditService.record(
                saved.getId(),
                saved.getEmail(),
                "USER_REGISTER",
                "USER",
                saved.getId() != null ? saved.getId().toString() : null,
                AuditOutcome.SUCCESS,
                "Customer registered successfully",
                ipAddress
        );

        return new RegisterResponse(UserProfileResponse.from(saved), true);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResponse login(LoginRequest request, String ipAddress) {
        String normalizedEmail = request.email().trim().toLowerCase();
        loginRateLimiter.checkAllowed("login:" + ipAddress + ":" + normalizedEmail);

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        if (user == null) {
            auditService.recordIndependent(null, normalizedEmail, "USER_LOGIN", "USER", null,
                    AuditOutcome.FAILURE, "Login failed: unknown email", ipAddress);
            throw new UnauthorizedException("Invalid email or password.");
        }

        String userIdStr = user.getId() != null ? user.getId().toString() : null;

        if (!user.isActive()) {
            auditService.recordIndependent(user.getId(), user.getEmail(), "USER_LOGIN", "USER", userIdStr,
                    AuditOutcome.FAILURE, "Login blocked: account deactivated", ipAddress);
            throw new UnauthorizedException("Your account is deactivated. Please contact support.");
        }

        if (user.isLockedNow()) {
            auditService.recordIndependent(user.getId(), user.getEmail(), "USER_LOGIN", "USER", userIdStr,
                    AuditOutcome.FAILURE, "Login blocked: account temporarily locked", ipAddress);
            throw new UnauthorizedException("Account temporarily locked due to repeated failed login attempts. Try again later.");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            boolean lockedNow = false;
            if (attempts >= maxFailedLoginAttempts) {
                lockedNow = true;
                user.setLockedUntil(Instant.now().plus(accountLockDurationMinutes, ChronoUnit.MINUTES));
                notificationService.createNotification(
                        user.getId(),
                        "Security Alert: Account Temporarily Locked",
                        "Multiple failed login attempts locked your account for " + accountLockDurationMinutes + " minutes.",
                        "SECURITY"
                );
            }
            userRepository.save(user);
            if (fraudDetectionService != null) {
                fraudDetectionService.recordFailedLoginAlert(user.getId(), attempts, lockedNow);
            }
            auditService.recordIndependent(user.getId(), user.getEmail(), "USER_LOGIN", "USER", userIdStr,
                    AuditOutcome.FAILURE, "Login failed: invalid credentials (attempt " + attempts + ")", ipAddress);
            throw new UnauthorizedException("Invalid email or password.");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(Instant.now());
        User saved = userRepository.save(user);

        AuthResponse response = issueTokenPair(saved);

        auditService.record(saved.getId(), saved.getEmail(), "USER_LOGIN", "USER", saved.getId().toString(),
                AuditOutcome.SUCCESS, "User logged in successfully", ipAddress);

        return response;
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResponse refresh(RefreshTokenRequest request, String ipAddress) {
        String tokenHash = TokenUtils.sha256Hex(request.refreshToken());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token."));

        if (existing.isRevoked()) {
            // Possible token reuse: revoke all active sessions for this user.
            refreshTokenRepository.revokeAllActiveByUserId(existing.getUserId(), Instant.now());
            auditService.record(existing.getUserId(), null, "TOKEN_REFRESH_REUSE", "REFRESH_TOKEN",
                    existing.getId().toString(), AuditOutcome.FAILURE,
                    "Revoked refresh token reuse detected; all user sessions revoked", ipAddress);
            throw new UnauthorizedException("Refresh token has been revoked. Please sign in again.");
        }

        if (existing.getExpiresAt().isBefore(Instant.now())) {
            existing.setRevoked(true);
            existing.setRevokedAt(Instant.now());
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("Refresh token has expired. Please sign in again.");
        }

        User user = userRepository.findById(existing.getUserId())
                .orElseThrow(() -> new UnauthorizedException("User no longer exists."));
        if (!user.isActive() || user.isLockedNow()) {
            throw new UnauthorizedException("Account is unavailable.");
        }

        String newRawRefresh = TokenUtils.generateSecureToken();
        String newHash = TokenUtils.sha256Hex(newRawRefresh);

        existing.setRevoked(true);
        existing.setRevokedAt(Instant.now());
        existing.setReplacedByTokenHash(newHash);
        refreshTokenRepository.save(existing);

        RefreshToken rotated = new RefreshToken();
        rotated.setUserId(user.getId());
        rotated.setTokenHash(newHash);
        rotated.setExpiresAt(Instant.now().plusMillis(refreshExpirationMs));
        refreshTokenRepository.save(rotated);

        FinovaUserPrincipal principal = new FinovaUserPrincipal(user);
        String accessToken = jwtService.generateAccessToken(principal);

        return new AuthResponse(
                accessToken,
                newRawRefresh,
                "Bearer",
                jwtService.getAccessExpirationMs(),
                UserProfileResponse.from(user)
        );
    }

    @Transactional
    public void logout(LogoutRequest request, FinovaUserPrincipal principal, String ipAddress) {
        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            String hash = TokenUtils.sha256Hex(request.refreshToken());
            refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
                if (!token.isRevoked()) {
                    token.setRevoked(true);
                    token.setRevokedAt(Instant.now());
                    refreshTokenRepository.save(token);
                }
            });
        } else if (principal != null) {
            refreshTokenRepository.revokeAllActiveByUserId(principal.getUserId(), Instant.now());
        }

        UUID actorId = principal != null ? principal.getUserId() : null;
        String actorEmail = principal != null ? principal.getEmail() : null;
        auditService.record(actorId, actorEmail, "USER_LOGOUT", "USER",
                actorId != null ? actorId.toString() : null, AuditOutcome.SUCCESS,
                "User logged out and refresh token revoked", ipAddress);
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request, String ipAddress) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from the current password.");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

        refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());

        notificationService.createNotification(
                user.getId(),
                "Password Updated",
                "Your Finova account password was changed. Existing sessions have been signed out.",
                "SECURITY"
        );
        auditService.record(user.getId(), user.getEmail(), "PASSWORD_CHANGE", "USER",
                user.getId().toString(), AuditOutcome.SUCCESS, "User changed password", ipAddress);
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request, String ipAddress) {
        String normalizedEmail = request.email().trim().toLowerCase();
        loginRateLimiter.checkAllowed("forgot:" + ipAddress + ":" + normalizedEmail);

        userRepository.findByEmailIgnoreCase(normalizedEmail).ifPresent(user -> {
            String rawToken = TokenUtils.generateSecureToken();
            PasswordResetToken resetToken = new PasswordResetToken();
            resetToken.setUserId(user.getId());
            resetToken.setTokenHash(TokenUtils.sha256Hex(rawToken));
            resetToken.setExpiresAt(Instant.now().plus(30, ChronoUnit.MINUTES));
            passwordResetTokenRepository.save(resetToken);

            String resetLink = frontendUrl + "/reset-password?token=" + rawToken;
            notificationService.sendEmailSafely(
                    user.getEmail(),
                    "Finova Password Reset Request",
                    "Use this link within 30 minutes to reset your Finova password: " + resetLink
            );
            auditService.record(user.getId(), user.getEmail(), "PASSWORD_RESET_REQUEST", "USER",
                    user.getId().toString(), AuditOutcome.SUCCESS, "Password reset requested", ipAddress);
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request, String ipAddress) {
        String tokenHash = TokenUtils.sha256Hex(request.token().trim());
        PasswordResetToken resetToken = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset token."));

        if (resetToken.isUsed() || resetToken.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Invalid or expired password reset token.");
        }

        User user = userRepository.findById(resetToken.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userRepository.save(user);

        resetToken.setUsed(true);
        resetToken.setUsedAt(Instant.now());
        passwordResetTokenRepository.save(resetToken);

        refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());

        auditService.record(user.getId(), user.getEmail(), "PASSWORD_RESET", "USER",
                user.getId().toString(), AuditOutcome.SUCCESS, "Password reset completed", ipAddress);
    }

    @Transactional
    public void verifyEmail(VerifyEmailRequest request, String ipAddress) {
        String tokenHash = TokenUtils.sha256Hex(request.token().trim());
        EmailVerificationToken token = emailVerificationTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired verification token."));

        if (token.isUsed() || token.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Invalid or expired verification token.");
        }

        User user = userRepository.findById(token.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        user.setEmailVerified(true);
        userRepository.save(user);

        token.setUsed(true);
        token.setUsedAt(Instant.now());
        emailVerificationTokenRepository.save(token);

        auditService.record(user.getId(), user.getEmail(), "EMAIL_VERIFY", "USER",
                user.getId().toString(), AuditOutcome.SUCCESS, "Email address verified", ipAddress);
    }

    private AuthResponse issueTokenPair(User user) {
        FinovaUserPrincipal principal = new FinovaUserPrincipal(user);
        String accessToken = jwtService.generateAccessToken(principal);

        String rawRefreshToken = TokenUtils.generateSecureToken();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(user.getId());
        refreshToken.setTokenHash(TokenUtils.sha256Hex(rawRefreshToken));
        refreshToken.setExpiresAt(Instant.now().plusMillis(refreshExpirationMs));
        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(
                accessToken,
                rawRefreshToken,
                "Bearer",
                jwtService.getAccessExpirationMs(),
                UserProfileResponse.from(user)
        );
    }
}

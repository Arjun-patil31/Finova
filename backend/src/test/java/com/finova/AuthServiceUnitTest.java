package com.finova;

import com.finova.audit.AuditService;
import com.finova.auth.AuthService;
import com.finova.auth.EmailVerificationTokenRepository;
import com.finova.auth.PasswordResetTokenRepository;
import com.finova.auth.RefreshTokenRepository;
import com.finova.auth.dto.LoginRequest;
import com.finova.auth.dto.RegisterRequest;
import com.finova.auth.dto.RegisterResponse;
import com.finova.exception.ConflictException;
import com.finova.exception.UnauthorizedException;
import com.finova.notification.NotificationService;
import com.finova.security.JwtService;
import com.finova.security.LoginRateLimiter;
import com.finova.user.Role;
import com.finova.user.RoleName;
import com.finova.user.RoleRepository;
import com.finova.user.User;
import com.finova.user.UserRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceUnitTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock
    private EmailVerificationTokenRepository emailVerificationTokenRepository;
    @Mock
    private AuditService auditService;
    @Mock
    private NotificationService notificationService;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        jwtService = new JwtService("UnitTestJwtSecretKeyThatIsLongEnoughForHS256Algorithm123456", 900000);
        LoginRateLimiter rateLimiter = new LoginRateLimiter(50);
        authService = new AuthService(
                userRepository,
                roleRepository,
                refreshTokenRepository,
                passwordResetTokenRepository,
                emailVerificationTokenRepository,
                passwordEncoder,
                jwtService,
                rateLimiter,
                auditService,
                notificationService,
                604800000L,
                5,
                15,
                "http://localhost:5173"
        );
    }

    @Test
    void registerAssignsCustomerRoleAndHashesPassword() {
        Role customerRole = new Role();
        customerRole.setName(RoleName.CUSTOMER);
        customerRole.setDescription("Customer");

        when(userRepository.existsByEmailIgnoreCase("jane.doe@finova.local")).thenReturn(false);
        when(roleRepository.findByName(RoleName.CUSTOMER)).thenReturn(Optional.of(customerRole));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            if (u.getId() == null) {
                ReflectionTestUtils.setField(u, "id", UUID.randomUUID());
            }
            return u;
        });

        RegisterRequest request = new RegisterRequest(
                "Jane", "Doe", "Jane.Doe@finova.local", "+919876543210", "FinovaPass@123"
        );

        RegisterResponse response = authService.register(request, "127.0.0.1");

        assertThat(response.user().email()).isEqualTo("jane.doe@finova.local");
        assertThat(response.user().roles()).containsExactly("CUSTOMER");
        assertThat(response.emailVerificationRequired()).isTrue();
        verify(emailVerificationTokenRepository).save(any());
        verify(notificationService).createNotification(any(), any(), any(), any());
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("dup@finova.local")).thenReturn(true);

        RegisterRequest request = new RegisterRequest(
                "Dup", "User", "dup@finova.local", "+919876543210", "FinovaPass@123"
        );

        assertThatThrownBy(() -> authService.register(request, "127.0.0.1"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void loginLocksAccountAfterFiveFailedAttempts() {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        user.setFirstName("Lock");
        user.setLastName("Test");
        user.setEmail("lock@finova.local");
        user.setPhone("+919876543210");
        user.setPasswordHash(passwordEncoder.encode("CorrectPass@123"));
        user.setActive(true);

        when(userRepository.findByEmailIgnoreCase("lock@finova.local")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        LoginRequest badRequest = new LoginRequest("lock@finova.local", "WrongPass@123");

        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> authService.login(badRequest, "127.0.0.1"))
                    .isInstanceOf(UnauthorizedException.class);
        }

        assertThat(user.getFailedLoginAttempts()).isEqualTo(5);
        assertThat(user.getLockedUntil()).isNotNull();

        LoginRequest validAfterLock = new LoginRequest("lock@finova.local", "CorrectPass@123");
        assertThatThrownBy(() -> authService.login(validAfterLock, "127.0.0.1"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("locked");
    }
}

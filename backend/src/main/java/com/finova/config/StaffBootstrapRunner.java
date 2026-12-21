package com.finova.config;

import com.finova.user.KycStatus;
import com.finova.user.Role;
import com.finova.user.RoleName;
import com.finova.user.RoleRepository;
import com.finova.user.User;
import com.finova.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Optional environment-driven staff bootstrapper for production/cloud deployments
 * where demo seeding is disabled. Creates up to 3 optional staff accounts (1 Admin
 * + 2 Loan Officers) only when explicitly configured via environment variables.
 */
@Component
@Order(10)
public class StaffBootstrapRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(StaffBootstrapRunner.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    private final String adminEmail;
    private final String adminPassword;
    private final String officer1Email;
    private final String officer1Password;
    private final String officer2Email;
    private final String officer2Password;

    public StaffBootstrapRunner(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${finova.bootstrap.admin-email:}") String adminEmail,
            @Value("${finova.bootstrap.admin-password:}") String adminPassword,
            @Value("${finova.bootstrap.officer1-email:}") String officer1Email,
            @Value("${finova.bootstrap.officer1-password:}") String officer1Password,
            @Value("${finova.bootstrap.officer2-email:}") String officer2Email,
            @Value("${finova.bootstrap.officer2-password:}") String officer2Password
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.officer1Email = officer1Email;
        this.officer1Password = officer1Password;
        this.officer2Email = officer2Email;
        this.officer2Password = officer2Password;
    }

    @Override
    public void run(String... args) {
        bootstrapAccount("Finova", "Administrator", adminEmail, adminPassword, "+91-9000000010", RoleName.ADMIN);
        bootstrapAccount("Senior", "Loan Officer 1", officer1Email, officer1Password, "+91-9000000011", RoleName.LOAN_OFFICER);
        bootstrapAccount("Senior", "Loan Officer 2", officer2Email, officer2Password, "+91-9000000012", RoleName.LOAN_OFFICER);
    }

    private void bootstrapAccount(
            String firstName,
            String lastName,
            String email,
            String rawPassword,
            String phone,
            RoleName roleName
    ) {
        if (email == null || email.isBlank() || rawPassword == null || rawPassword.isBlank()) {
            return;
        }
        String normalized = email.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalized)) {
            return;
        }
        Role role = roleRepository.findByName(roleName).orElse(null);
        if (role == null) {
            return;
        }

        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(normalized);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setActive(true);
        user.setEmailVerified(true);
        user.setKycStatus(KycStatus.VERIFIED);
        user.getRoles().add(role);
        userRepository.save(user);
        log.info("Bootstrapped optional {} account for {}", roleName, normalized);
    }
}

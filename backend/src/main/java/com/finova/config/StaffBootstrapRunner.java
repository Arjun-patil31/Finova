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
 * where demo seeding is disabled. Creates optional staff accounts (1 Admin
 * + 1 Loan Officer) only when explicitly configured via environment variables.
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
    private final String officerEmail;
    private final String officerPassword;

    public StaffBootstrapRunner(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${finova.bootstrap.admin-email:}") String adminEmail,
            @Value("${finova.bootstrap.admin-password:}") String adminPassword,
            @Value("${finova.bootstrap.officer-email:}") String officerEmail,
            @Value("${finova.bootstrap.officer-password:}") String officerPassword
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.officerEmail = officerEmail;
        this.officerPassword = officerPassword;
    }

    @Override
    public void run(String... args) {
        bootstrapAccount("Finova", "Administrator", adminEmail, adminPassword, "+91-9000000010", RoleName.ADMIN);
        bootstrapAccount("Senior", "Loan Officer", officerEmail, officerPassword, "+91-9000000011", RoleName.LOAN_OFFICER);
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

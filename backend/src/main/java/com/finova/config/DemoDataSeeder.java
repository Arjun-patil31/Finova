package com.finova.config;

import com.finova.notification.NotificationService;
import com.finova.user.KycStatus;
import com.finova.user.Role;
import com.finova.user.RoleName;
import com.finova.user.RoleRepository;
import com.finova.user.User;
import com.finova.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "finova.demo.seed-enabled", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    public DemoDataSeeder(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            NotificationService notificationService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedUserIfAbsent(
                "Vikram", "Mehta", "admin@finova.local", "+91-9000000001",
                "FinovaAdmin@2026!", RoleName.ADMIN, KycStatus.VERIFIED
        );
        seedUserIfAbsent(
                "Ananya", "Rao", "officer1@finova.local", "+91-9000000002",
                "FinovaOfficer@2026!", RoleName.LOAN_OFFICER, KycStatus.VERIFIED
        );
        seedUserIfAbsent(
                "Rohan", "Kulkarni", "officer2@finova.local", "+91-9000000003",
                "FinovaOfficer@2026!", RoleName.LOAN_OFFICER, KycStatus.VERIFIED
        );
        seedUserIfAbsent(
                "Aarav", "Sharma", "aarav.sharma@finova.local", "+91-9876543210",
                "FinovaUser@2026!", RoleName.CUSTOMER, KycStatus.VERIFIED
        );
        seedUserIfAbsent(
                "Priya", "Nair", "priya.nair@finova.local", "+91-9876543211",
                "FinovaUser@2026!", RoleName.CUSTOMER, KycStatus.PENDING
        );
        log.info("Finova demo seed verification completed.");
    }

    private void seedUserIfAbsent(
            String firstName,
            String lastName,
            String email,
            String phone,
            String rawPassword,
            RoleName roleName,
            KycStatus kycStatus
    ) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException("Role missing: " + roleName));

        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setKycStatus(kycStatus);
        user.setEmailVerified(true);
        user.setActive(true);
        user.setCountry("India");
        user.getRoles().add(role);
        User saved = userRepository.save(user);

        notificationService.createNotification(
                saved.getId(),
                "Finova Demo Account Ready",
                "Welcome " + firstName + "! This simulated demo account is ready for testing.",
                "SYSTEM"
        );
    }
}

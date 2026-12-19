package com.finova.config;

import com.finova.account.AccountType;
import com.finova.account.BankAccountRepository;
import com.finova.account.BankAccountService;
import com.finova.account.dto.BankAccountResponse;
import com.finova.account.dto.CreateAccountRequest;
import com.finova.beneficiary.BeneficiaryRepository;
import com.finova.beneficiary.BeneficiaryService;
import com.finova.beneficiary.dto.CreateBeneficiaryRequest;
import com.finova.notification.NotificationService;
import com.finova.transaction.TransactionCoordinator;
import com.finova.transaction.dto.DepositWithdrawRequest;
import com.finova.transaction.dto.TransferRequest;
import com.finova.user.KycStatus;
import com.finova.user.Role;
import com.finova.user.RoleName;
import com.finova.user.RoleRepository;
import com.finova.user.User;
import com.finova.user.UserRepository;
import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "finova.demo.seed-enabled", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;
    private final BankAccountRepository bankAccountRepository;
    private final BankAccountService bankAccountService;
    private final TransactionCoordinator transactionCoordinator;
    private final BeneficiaryRepository beneficiaryRepository;
    private final BeneficiaryService beneficiaryService;

    public DemoDataSeeder(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            NotificationService notificationService,
            BankAccountRepository bankAccountRepository,
            BankAccountService bankAccountService,
            TransactionCoordinator transactionCoordinator,
            BeneficiaryRepository beneficiaryRepository,
            BeneficiaryService beneficiaryService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
        this.bankAccountRepository = bankAccountRepository;
        this.bankAccountService = bankAccountService;
        this.transactionCoordinator = transactionCoordinator;
        this.beneficiaryRepository = beneficiaryRepository;
        this.beneficiaryService = beneficiaryService;
    }

    @Override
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
        User aarav = seedUserIfAbsent(
                "Aarav", "Sharma", "aarav.sharma@finova.local", "+91-9876543210",
                "FinovaUser@2026!", RoleName.CUSTOMER, KycStatus.VERIFIED
        );
        seedUserIfAbsent(
                "Priya", "Nair", "priya.nair@finova.local", "+91-9876543211",
                "FinovaUser@2026!", RoleName.CUSTOMER, KycStatus.PENDING
        );
        User kabir = seedUserIfAbsent(
                "Kabir", "Verma", "kabir.verma@finova.local", "+91-9876543212",
                "FinovaUser@2026!", RoleName.CUSTOMER, KycStatus.VERIFIED
        );

        seedSampleBankingData(aarav, kabir);
        log.info("Finova demo seed verification completed.");
    }

    private void seedSampleBankingData(User aarav, User kabir) {
        if (!bankAccountRepository.findByUserIdOrderByCreatedAtDesc(aarav.getId()).isEmpty()) {
            return;
        }

        BankAccountResponse aaravSavings = bankAccountService.createAccount(
                aarav.getId(), new CreateAccountRequest(AccountType.SAVINGS, new BigDecimal("100000.00"))
        );
        BankAccountResponse aaravCurrent = bankAccountService.createAccount(
                aarav.getId(), new CreateAccountRequest(AccountType.CURRENT, new BigDecimal("250000.00"))
        );
        BankAccountResponse kabirSavings = bankAccountService.createAccount(
                kabir.getId(), new CreateAccountRequest(AccountType.SAVINGS, new BigDecimal("100000.00"))
        );

        transactionCoordinator.deposit(
                aarav.getId(),
                new DepositWithdrawRequest(aaravSavings.id(), new BigDecimal("85000.00"),
                        "Simulated Salary Credit", "SALARY", "seed-salary-aarav"),
                null
        );
        transactionCoordinator.deposit(
                aarav.getId(),
                new DepositWithdrawRequest(aaravCurrent.id(), new BigDecimal("42500.00"),
                        "Business Reserve Deposit", "DEPOSIT", "seed-current-aarav"),
                null
        );
        transactionCoordinator.deposit(
                kabir.getId(),
                new DepositWithdrawRequest(kabirSavings.id(), new BigDecimal("35000.00"),
                        "Opening Balance Deposit", "SALARY", "seed-salary-kabir"),
                null
        );

        transactionCoordinator.withdraw(
                aarav.getId(),
                new DepositWithdrawRequest(aaravSavings.id(), new BigDecimal("3200.00"),
                        "Utility & Broadband Bill", "UTILITIES", "seed-util-aarav"),
                null
        );
        transactionCoordinator.withdraw(
                aarav.getId(),
                new DepositWithdrawRequest(aaravSavings.id(), new BigDecimal("4800.00"),
                        "Groceries & Dining", "FOOD", "seed-food-aarav"),
                null
        );

        if (!beneficiaryRepository.existsByOwnerUserIdAndAccountNumber(aarav.getId(), kabirSavings.accountNumber())) {
            beneficiaryService.addBeneficiary(
                    aarav.getId(),
                    new CreateBeneficiaryRequest("Kabir Verma", kabirSavings.accountNumber(), kabirSavings.ifscCode(), "Kabir")
            );
        }

        transactionCoordinator.transfer(
                aarav.getId(),
                new TransferRequest(
                        aaravSavings.id(),
                        kabirSavings.accountNumber(),
                        null,
                        new BigDecimal("6500.00"),
                        "Monthly Rent Split",
                        "TRANSFER",
                        "seed-transfer-aarav-kabir"
                ),
                null
        );
    }

    private User seedUserIfAbsent(
            String firstName,
            String lastName,
            String email,
            String phone,
            String rawPassword,
            RoleName roleName,
            KycStatus kycStatus
    ) {
        return userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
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
            return saved;
        });
    }
}

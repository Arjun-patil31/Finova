package com.finova.config;

import com.finova.account.AccountType;
import com.finova.account.BankAccountRepository;
import com.finova.account.BankAccountService;
import com.finova.account.dto.BankAccountResponse;
import com.finova.account.dto.CreateAccountRequest;
import com.finova.beneficiary.BeneficiaryRepository;
import com.finova.beneficiary.BeneficiaryService;
import com.finova.beneficiary.dto.CreateBeneficiaryRequest;
import com.finova.emi.EmiSchedulerService;
import com.finova.emi.LoanRepaymentCoordinator;
import com.finova.emi.dto.LoanResponse;
import com.finova.emi.dto.PayEmiRequest;
import com.finova.fraud.FraudAlert;
import com.finova.fraud.FraudAlertRepository;
import com.finova.fraud.FraudAlertStatus;
import com.finova.fraud.FraudSeverity;
import com.finova.loan.LoanApplicationRepository;
import com.finova.loan.LoanApplicationService;
import com.finova.loan.LoanDisbursementService;
import com.finova.loan.LoanRepository;
import com.finova.loan.LoanType;
import com.finova.loan.LoanTypeRepository;
import com.finova.loan.dto.LoanApplicationResponse;
import com.finova.loan.dto.SubmitLoanApplicationRequest;
import com.finova.notification.NotificationService;
import com.finova.savings.SavingsAndCardsService;
import com.finova.savings.SavingsGoalRepository;
import com.finova.savings.dto.SavingsDtos;
import com.finova.support.SupportService;
import com.finova.support.SupportTicketRepository;
import com.finova.support.TicketCategory;
import com.finova.support.TicketPriority;
import com.finova.support.dto.SupportDtos;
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
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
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
    private final LoanTypeRepository loanTypeRepository;
    private final LoanApplicationRepository loanApplicationRepository;
    private final LoanApplicationService loanApplicationService;
    private final LoanRepository loanRepository;
    private final LoanDisbursementService loanDisbursementService;
    private final LoanRepaymentCoordinator loanRepaymentCoordinator;
    private final EmiSchedulerService emiSchedulerService;
    private final SupportTicketRepository supportTicketRepository;
    private final SupportService supportService;
    private final SavingsGoalRepository savingsGoalRepository;
    private final SavingsAndCardsService savingsAndCardsService;
    private final FraudAlertRepository fraudAlertRepository;

    public DemoDataSeeder(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            NotificationService notificationService,
            BankAccountRepository bankAccountRepository,
            BankAccountService bankAccountService,
            TransactionCoordinator transactionCoordinator,
            BeneficiaryRepository beneficiaryRepository,
            BeneficiaryService beneficiaryService,
            LoanTypeRepository loanTypeRepository,
            LoanApplicationRepository loanApplicationRepository,
            LoanApplicationService loanApplicationService,
            LoanRepository loanRepository,
            LoanDisbursementService loanDisbursementService,
            LoanRepaymentCoordinator loanRepaymentCoordinator,
            EmiSchedulerService emiSchedulerService,
            SupportTicketRepository supportTicketRepository,
            SupportService supportService,
            SavingsGoalRepository savingsGoalRepository,
            SavingsAndCardsService savingsAndCardsService,
            FraudAlertRepository fraudAlertRepository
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
        this.loanTypeRepository = loanTypeRepository;
        this.loanApplicationRepository = loanApplicationRepository;
        this.loanApplicationService = loanApplicationService;
        this.loanRepository = loanRepository;
        this.loanDisbursementService = loanDisbursementService;
        this.loanRepaymentCoordinator = loanRepaymentCoordinator;
        this.emiSchedulerService = emiSchedulerService;
        this.supportTicketRepository = supportTicketRepository;
        this.supportService = supportService;
        this.savingsGoalRepository = savingsGoalRepository;
        this.savingsAndCardsService = savingsAndCardsService;
        this.fraudAlertRepository = fraudAlertRepository;
    }

    @Override
    public void run(String... args) {
        seedUserIfAbsent(
                "Vikram", "Mehta", "admin@finova.local", "+91-9000000001",
                "FinovaAdmin@2026!", RoleName.ADMIN, KycStatus.VERIFIED
        );
        User officer1 = seedUserIfAbsent(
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
        seedSampleLoanApplications(aarav, kabir, officer1);
        seedSampleActiveLoan(aarav, officer1);
        seedSamplePhase5And6Data(aarav, kabir);
        log.info("Finova demo seed verification completed.");
    }

    private void seedSampleLoanApplications(User aarav, User kabir, User officer1) {
        if (loanApplicationRepository.count() > 0) {
            return;
        }
        LoanType personal = loanTypeRepository.findByCode("FINV_PERSONAL").orElse(null);
        LoanType vehicle = loanTypeRepository.findByCode("FINV_VEHICLE").orElse(null);
        LoanType business = loanTypeRepository.findByCode("FINV_BUSINESS").orElse(null);
        if (personal == null || vehicle == null || business == null) {
            return;
        }

        var aaravAccounts = bankAccountRepository.findByUserIdOrderByCreatedAtDesc(aarav.getId());
        var kabirAccounts = bankAccountRepository.findByUserIdOrderByCreatedAtDesc(kabir.getId());
        if (aaravAccounts.isEmpty() || kabirAccounts.isEmpty()) {
            return;
        }

        // 1. Pending Personal Loan (Low Risk)
        loanApplicationService.submitApplication(
                aarav.getId(),
                new SubmitLoanApplicationRequest(
                        personal.getId(), aaravAccounts.get(0).getId(),
                        new BigDecimal("300000.00"), 36,
                        "Home renovation & furnishing", "SALARIED", "Finova Tech Pvt Ltd",
                        5, new BigDecimal("115000.00"), new BigDecimal("10000.00"), 790
                )
        );

        try {
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(
                            officer1.getEmail(),
                            null,
                            java.util.List.of(new SimpleGrantedAuthority("ROLE_LOAN_OFFICER"))
                    )
            );
            // 2. Approved Vehicle Loan
            LoanApplicationResponse vehicleApp = loanApplicationService.submitApplication(
                    kabir.getId(),
                    new SubmitLoanApplicationRequest(
                            vehicle.getId(), kabirAccounts.get(0).getId(),
                            new BigDecimal("650000.00"), 48,
                            "Electric sedan purchase", "SALARIED", "Apex Logistics",
                            4, new BigDecimal("95000.00"), new BigDecimal("5000.00"), 765
                    )
            );
            loanApplicationService.verifyApplication(vehicleApp.id(), officer1.getId(), officer1.getEmail(), "Income & KYC verified");
            loanApplicationService.approveApplication(vehicleApp.id(), officer1.getId(), officer1.getEmail(), "Strong creditworthiness and low DTI");

            // 3. Rejected Business Loan (High DTI)
            LoanApplicationResponse bizApp = loanApplicationService.submitApplication(
                    kabir.getId(),
                    new SubmitLoanApplicationRequest(
                            business.getId(), kabirAccounts.get(0).getId(),
                            new BigDecimal("2500000.00"), 24,
                            "Warehouse expansion", "SELF_EMPLOYED", "Verma Traders",
                            1, new BigDecimal("55000.00"), new BigDecimal("35000.00"), 585
                    )
            );
            loanApplicationService.rejectApplication(
                    bizApp.id(), officer1.getId(), officer1.getEmail(),
                    "Debt-to-income ratio exceeds policy threshold for requested tenure."
            );
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void seedSampleActiveLoan(User aarav, User officer1) {
        if (loanRepository.count() > 0) {
            return;
        }
        LoanType edu = loanTypeRepository.findByCode("FINV_EDUCATION").orElse(null);
        var aaravAccounts = bankAccountRepository.findByUserIdOrderByCreatedAtDesc(aarav.getId());
        if (edu == null || aaravAccounts.isEmpty()) {
            return;
        }

        try {
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(
                            officer1.getEmail(),
                            null,
                            java.util.List.of(new SimpleGrantedAuthority("ROLE_LOAN_OFFICER"))
                    )
            );
            LoanApplicationResponse eduApp = loanApplicationService.submitApplication(
                    aarav.getId(),
                    new SubmitLoanApplicationRequest(
                            edu.getId(), aaravAccounts.get(0).getId(),
                            new BigDecimal("240000.00"), 24,
                            "Cloud Architecture Certification", "SALARIED", "Finova Tech Pvt Ltd",
                            5, new BigDecimal("115000.00"), new BigDecimal("10000.00"), 790
                    )
            );
            loanApplicationService.verifyApplication(eduApp.id(), officer1.getId(), officer1.getEmail(), "Verified salary slips & KYC");
            loanApplicationService.approveApplication(eduApp.id(), officer1.getId(), officer1.getEmail(), "Approved for immediate disbursement");

            LocalDate pastAnchor = LocalDate.now(ZoneOffset.UTC).minusMonths(2).minusDays(3);
            LoanResponse disbursed = loanDisbursementService.disburseLoanWithAnchorDate(
                    eduApp.id(), officer1.getId(), officer1.getEmail(), aaravAccounts.get(0).getId(), pastAnchor
            );
            loanRepaymentCoordinator.payEmi(
                    aarav.getId(),
                    disbursed.id(),
                    new PayEmiRequest(aaravAccounts.get(0).getId(), null, "seed-emi-1-aarav"),
                    null
            );
            emiSchedulerService.runDailyEmiSweep(LocalDate.now(ZoneOffset.UTC));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void seedSamplePhase5And6Data(User aarav, User kabir) {
        if (supportTicketRepository.count() == 0) {
            supportService.createTicket(
                    kabir.getId(),
                    new SupportDtos.CreateTicketRequest(
                            TicketCategory.EMI,
                            "Question on auto-debit cycle date",
                            "Please confirm if my EMI auto-debit runs at midnight UTC on the scheduled due date.",
                            TicketPriority.LOW
                    )
            );
        }

        var aaravAccounts = bankAccountRepository.findByUserIdOrderByCreatedAtDesc(aarav.getId());
        if (!aaravAccounts.isEmpty() && savingsGoalRepository.count() == 0) {
            SavingsDtos.SavingsGoalResponse goal = savingsAndCardsService.createGoal(
                    aarav.getId(),
                    new SavingsDtos.CreateGoalRequest(
                            "Emergency Reserve Fund",
                            new BigDecimal("100000.00"),
                            aaravAccounts.get(0).getId(),
                            LocalDate.now(ZoneOffset.UTC).plusMonths(8)
                    )
            );
            savingsAndCardsService.contributeToGoal(
                    aarav.getId(),
                    goal.id(),
                    new SavingsDtos.ContributeGoalRequest(aaravAccounts.get(0).getId(), new BigDecimal("5000.00"))
            );
            savingsAndCardsService.openFixedDeposit(
                    aarav.getId(),
                    new SavingsDtos.OpenFixedDepositRequest(aaravAccounts.get(0).getId(), new BigDecimal("15000.00"), 12)
            );
            savingsAndCardsService.issueVirtualCard(aarav.getId(), aaravAccounts.get(0).getId());
        }

        if (fraudAlertRepository.count() == 0) {
            FraudAlert sample = new FraudAlert();
            sample.setAlertReference("FRD-20261220-100001");
            sample.setUser(aarav);
            sample.setRuleCode("LARGE_TRANSFER");
            sample.setReason("Demo alert: Simulated high-value transfer review queued for administrator confirmation.");
            sample.setSeverity(FraudSeverity.MEDIUM);
            sample.setStatus(FraudAlertStatus.OPEN);
            fraudAlertRepository.save(sample);
        }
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

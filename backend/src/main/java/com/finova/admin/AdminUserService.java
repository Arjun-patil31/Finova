package com.finova.admin;

import com.finova.account.AccountStatus;
import com.finova.account.BankAccountRepository;
import com.finova.audit.AuditLog;
import com.finova.audit.AuditLogRepository;
import com.finova.audit.AuditOutcome;
import com.finova.audit.AuditService;
import com.finova.emi.EmiScheduleRepository;
import com.finova.emi.EmiStatus;
import com.finova.exception.BadRequestException;
import com.finova.exception.ConflictException;
import com.finova.exception.ResourceNotFoundException;
import com.finova.fraud.FraudAlertRepository;
import com.finova.fraud.FraudAlertStatus;
import com.finova.loan.LoanApplicationRepository;
import com.finova.loan.LoanApplicationStatus;
import com.finova.loan.LoanRepository;
import com.finova.loan.LoanStatus;
import com.finova.support.SupportTicketRepository;
import com.finova.support.TicketStatus;
import com.finova.transaction.TransactionRepository;
import com.finova.user.Role;
import com.finova.user.RoleName;
import com.finova.user.RoleRepository;
import com.finova.user.User;
import com.finova.user.UserProfileResponse;
import com.finova.user.UserRepository;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AuditLogRepository auditLogRepository;
    private final BankAccountRepository bankAccountRepository;
    private final TransactionRepository transactionRepository;
    private final LoanApplicationRepository loanApplicationRepository;
    private final LoanRepository loanRepository;
    private final EmiScheduleRepository emiScheduleRepository;
    private final FraudAlertRepository fraudAlertRepository;
    private final SupportTicketRepository supportTicketRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public AdminUserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            AuditLogRepository auditLogRepository,
            BankAccountRepository bankAccountRepository,
            TransactionRepository transactionRepository,
            LoanApplicationRepository loanApplicationRepository,
            LoanRepository loanRepository,
            EmiScheduleRepository emiScheduleRepository,
            FraudAlertRepository fraudAlertRepository,
            SupportTicketRepository supportTicketRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.auditLogRepository = auditLogRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.transactionRepository = transactionRepository;
        this.loanApplicationRepository = loanApplicationRepository;
        this.loanRepository = loanRepository;
        this.emiScheduleRepository = emiScheduleRepository;
        this.fraudAlertRepository = fraudAlertRepository;
        this.supportTicketRepository = supportTicketRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Page<UserProfileResponse> listUsers(RoleName role, String search, Pageable pageable) {
        String pattern = (search == null || search.isBlank())
                ? "%"
                : "%" + search.trim().toLowerCase() + "%";
        return userRepository.searchUsers(role, pattern, pageable)
                .map(UserProfileResponse::from);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UserProfileResponse createStaffAccount(CreateStaffRequest request, UUID adminId, String adminEmail) {
        if (request.role() == RoleName.CUSTOMER) {
            throw new BadRequestException("Use public registration for CUSTOMER accounts. Staff endpoint creates LOAN_OFFICER or ADMIN.");
        }
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("A user with this email already exists.");
        }

        Role role = roleRepository.findByName(request.role())
                .orElseThrow(() -> new IllegalStateException("Role not found: " + request.role()));

        User staff = new User();
        staff.setFirstName(request.firstName().trim());
        staff.setLastName(request.lastName().trim());
        staff.setEmail(normalizedEmail);
        staff.setPhone(request.phone().trim());
        staff.setPasswordHash(passwordEncoder.encode(request.password()));
        staff.setEmailVerified(true);
        staff.setActive(true);
        staff.getRoles().add(role);

        User saved = userRepository.save(staff);
        auditService.record(
                adminId,
                adminEmail,
                "ADMIN_CREATE_STAFF",
                "USER",
                saved.getId().toString(),
                AuditOutcome.SUCCESS,
                "Created " + request.role() + " account for " + saved.getEmail(),
                null
        );
        return UserProfileResponse.from(saved);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public UserProfileResponse updateActiveStatus(UUID targetUserId, boolean active, UUID adminId, String adminEmail) {
        if (targetUserId.equals(adminId) && !active) {
            throw new BadRequestException("Administrators cannot deactivate their own account.");
        }
        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setActive(active);
        if (active) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
        }
        User saved = userRepository.save(user);
        auditService.record(
                adminId,
                adminEmail,
                active ? "ADMIN_ACTIVATE_USER" : "ADMIN_DEACTIVATE_USER",
                "USER",
                saved.getId().toString(),
                AuditOutcome.SUCCESS,
                "Set user active=" + active + " for " + saved.getEmail(),
                null
        );
        return UserProfileResponse.from(saved);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Map<String, Object> getSystemOverview() {
        long totalUsers = userRepository.count();
        long customers = userRepository.countByRoles_Name(RoleName.CUSTOMER);
        long officers = userRepository.countByRoles_Name(RoleName.LOAN_OFFICER);
        long admins = userRepository.countByRoles_Name(RoleName.ADMIN);
        long totalAccounts = bankAccountRepository.count();
        long activeAccounts = bankAccountRepository.countByStatus(AccountStatus.ACTIVE);
        long frozenAccounts = bankAccountRepository.countByStatus(AccountStatus.FROZEN);
        long pendingApps = loanApplicationRepository.countByStatus(LoanApplicationStatus.PENDING)
                + loanApplicationRepository.countByStatus(LoanApplicationStatus.DOCUMENTS_REQUIRED)
                + loanApplicationRepository.countByStatus(LoanApplicationStatus.VERIFIED);
        long approvedApps = loanApplicationRepository.countByStatus(LoanApplicationStatus.APPROVED)
                + loanApplicationRepository.countByStatus(LoanApplicationStatus.ACTIVE)
                + loanApplicationRepository.countByStatus(LoanApplicationStatus.CLOSED);
        long rejectedApps = loanApplicationRepository.countByStatus(LoanApplicationStatus.REJECTED);
        long activeLoans = loanRepository.countByStatus(LoanStatus.ACTIVE);
        long overdueEmis = emiScheduleRepository.countByStatus(EmiStatus.OVERDUE);

        return Map.ofEntries(
                Map.entry("totalUsers", totalUsers),
                Map.entry("totalCustomers", customers),
                Map.entry("totalLoanOfficers", officers),
                Map.entry("totalAdmins", admins),
                Map.entry("totalBankAccounts", totalAccounts),
                Map.entry("activeBankAccounts", activeAccounts),
                Map.entry("frozenBankAccounts", frozenAccounts),
                Map.entry("totalSimulatedBalances", bankAccountRepository.sumCustomerBalances()),
                Map.entry("totalTransactionVolume", transactionRepository.sumCompletedVolume()),
                Map.entry("pendingApplications", pendingApps),
                Map.entry("approvedLoans", approvedApps),
                Map.entry("rejectedLoans", rejectedApps),
                Map.entry("activeLoans", activeLoans),
                Map.entry("totalLoansDisbursed", loanRepository.sumTotalDisbursedPrincipal()),
                Map.entry("outstandingLoanAmount", loanRepository.sumActiveOutstandingPrincipal()),
                Map.entry("overdueEmis", overdueEmis),
                Map.entry("openFraudAlerts", fraudAlertRepository.countByStatus(FraudAlertStatus.OPEN)),
                Map.entry("openSupportTickets", supportTicketRepository.countByStatus(TicketStatus.OPEN))
        );
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Page<AuditLog> listAuditLogs(AuditOutcome outcome, String search, Pageable pageable) {
        if (outcome == null && (search == null || search.isBlank())) {
            return auditLogRepository.findAllByOrderByCreatedAtDesc(pageable);
        }
        String pattern = (search == null || search.isBlank())
                ? "%"
                : "%" + search.trim().toLowerCase() + "%";
        return auditLogRepository.searchLogs(outcome, pattern, pageable);
    }
}

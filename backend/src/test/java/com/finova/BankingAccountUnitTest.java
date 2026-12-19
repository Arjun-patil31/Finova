package com.finova;

import com.finova.account.AccountNumberGenerator;
import com.finova.account.AccountStatus;
import com.finova.account.AccountType;
import com.finova.account.ActiveLoanCheckService;
import com.finova.account.BankAccount;
import com.finova.account.BankAccountRepository;
import com.finova.account.BankAccountService;
import com.finova.account.dto.BankAccountResponse;
import com.finova.account.dto.CreateAccountRequest;
import com.finova.audit.AuditService;
import com.finova.exception.BadRequestException;
import com.finova.ledger.LedgerService;
import com.finova.notification.NotificationService;
import com.finova.user.KycStatus;
import com.finova.user.User;
import com.finova.user.UserRepository;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BankingAccountUnitTest {

    @Mock
    private BankAccountRepository bankAccountRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ActiveLoanCheckService activeLoanCheckService;
    @Mock
    private LedgerService ledgerService;
    @Mock
    private AuditService auditService;
    @Mock
    private NotificationService notificationService;

    private BankAccountService bankAccountService;

    @BeforeEach
    void setUp() {
        AccountNumberGenerator generator = new AccountNumberGenerator(bankAccountRepository);
        bankAccountService = new BankAccountService(
                bankAccountRepository,
                userRepository,
                generator,
                activeLoanCheckService,
                ledgerService,
                auditService,
                notificationService
        );
    }

    @Test
    void createAccountRequiresVerifiedKyc() {
        UUID userId = UUID.randomUUID();
        User pendingUser = new User();
        ReflectionTestUtils.setField(pendingUser, "id", userId);
        pendingUser.setKycStatus(KycStatus.PENDING);

        when(userRepository.findById(userId)).thenReturn(Optional.of(pendingUser));

        assertThatThrownBy(() -> bankAccountService.createAccount(
                userId, new CreateAccountRequest(AccountType.SAVINGS, new BigDecimal("50000.00"))
        ))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("KYC");
    }

    @Test
    void createAccountGeneratesUniqueNumberAndIfscForVerifiedUser() {
        UUID userId = UUID.randomUUID();
        User verifiedUser = new User();
        ReflectionTestUtils.setField(verifiedUser, "id", userId);
        verifiedUser.setFirstName("Riya");
        verifiedUser.setLastName("Sen");
        verifiedUser.setEmail("riya@finova.local");
        verifiedUser.setKycStatus(KycStatus.VERIFIED);

        when(userRepository.findById(userId)).thenReturn(Optional.of(verifiedUser));
        when(bankAccountRepository.existsByAccountNumber(any())).thenReturn(false);
        when(bankAccountRepository.save(any(BankAccount.class))).thenAnswer(inv -> {
            BankAccount acc = inv.getArgument(0);
            ReflectionTestUtils.setField(acc, "id", UUID.randomUUID());
            return acc;
        });

        BankAccountResponse created = bankAccountService.createAccount(
                userId, new CreateAccountRequest(AccountType.SAVINGS, null)
        );

        assertThat(created.accountNumber()).startsWith("4010").hasSize(14);
        assertThat(created.ifscCode()).isEqualTo("FINV0000101");
        assertThat(created.status()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(created.balance()).isEqualByComparingTo("0.00");
    }

    @Test
    void closeAccountRejectsNonZeroBalance() {
        UUID userId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        User owner = new User();
        ReflectionTestUtils.setField(owner, "id", userId);

        BankAccount account = new BankAccount();
        ReflectionTestUtils.setField(account, "id", accountId);
        account.setUser(owner);
        account.setStatus(AccountStatus.ACTIVE);
        account.setBalance(new BigDecimal("150.00"));

        when(bankAccountRepository.findByIdForUpdate(accountId)).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> bankAccountService.closeAccount(userId, accountId))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("zero");
    }
}

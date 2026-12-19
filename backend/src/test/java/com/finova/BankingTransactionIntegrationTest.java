package com.finova;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finova.account.AccountType;
import com.finova.account.BankAccount;
import com.finova.account.BankAccountRepository;
import com.finova.account.dto.AccountDepositWithdrawBody;
import com.finova.account.dto.CreateAccountRequest;
import com.finova.account.dto.UpdateAccountLimitRequest;
import com.finova.auth.dto.LoginRequest;
import com.finova.auth.dto.RegisterRequest;
import com.finova.beneficiary.dto.CreateBeneficiaryRequest;
import com.finova.ledger.LedgerEntry;
import com.finova.ledger.LedgerEntryRepository;
import com.finova.ledger.LedgerEntryType;
import com.finova.transaction.TransactionCoordinator;
import com.finova.transaction.TransactionStatus;
import com.finova.transaction.dto.DepositWithdrawRequest;
import com.finova.transaction.dto.TransferRequest;
import com.finova.user.KycStatus;
import com.finova.user.User;
import com.finova.user.UserRepository;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BankingTransactionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private BankAccountRepository bankAccountRepository;
    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;
    @Autowired
    private TransactionCoordinator transactionCoordinator;

    @Test
    void endToEndTransferScenarioAndSecurityConstraints() throws Exception {
        String customerAEmail = "custA." + UUID.randomUUID().toString().substring(0, 8) + "@finova.local";
        String customerBEmail = "custB." + UUID.randomUUID().toString().substring(0, 8) + "@finova.local";

        String tokenA = registerVerifyKycAndLogin(customerAEmail, "Customer", "Alpha", true);
        String tokenB = registerVerifyKycAndLogin(customerBEmail, "Customer", "Beta", true);
        String adminToken = loginAndGetToken("admin@finova.local", "FinovaAdmin@2026!");
        String officerToken = loginAndGetToken("officer1@finova.local", "FinovaOfficer@2026!");

        // Create accounts for Customer A and Customer B (low daily limit on A to also verify limit enforcement)
        JsonNode accA = createAccount(tokenA, AccountType.SAVINGS, new BigDecimal("40000.00"));
        JsonNode accB = createAccount(tokenB, AccountType.CURRENT, new BigDecimal("100000.00"));

        UUID accAId = UUID.fromString(accA.get("id").asText());
        String accANum = accA.get("accountNumber").asText();
        UUID accBId = UUID.fromString(accB.get("id").asText());
        String accBNum = accB.get("accountNumber").asText();
        String accBIfsc = accB.get("ifscCode").asText();

        // Unverified KYC customer cannot open bank account
        String unverifiedEmail = "unver." + UUID.randomUUID().toString().substring(0, 8) + "@finova.local";
        String unverifiedToken = registerVerifyKycAndLogin(unverifiedEmail, "Unver", "User", false);
        mockMvc.perform(post("/api/accounts")
                        .header("Authorization", "Bearer " + unverifiedToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAccountRequest(AccountType.SAVINGS, null))))
                .andExpect(status().isBadRequest());

        // Deposit 50,000 into Customer A and 20,000 into Customer B via /api/accounts/{id}/deposit
        mockMvc.perform(post("/api/accounts/" + accAId + "/deposit")
                        .header("Authorization", "Bearer " + tokenA)
                        .header("Idempotency-Key", "dep-a-" + accAId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AccountDepositWithdrawBody(new BigDecimal("50000.00"), "Demo Deposit A", "SALARY", null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.amount").value(50000.00));

        mockMvc.perform(post("/api/accounts/" + accBId + "/deposit")
                        .header("Authorization", "Bearer " + tokenB)
                        .header("Idempotency-Key", "dep-b-" + accBId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AccountDepositWithdrawBody(new BigDecimal("20000.00"), "Demo Deposit B", "DEPOSIT", null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.amount").value(20000.00));

        // Add Customer B as Customer A's beneficiary; verify duplicate prevention & unauthorized delete rejection
        MvcResult benResult = mockMvc.perform(post("/api/beneficiaries")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateBeneficiaryRequest("Customer Beta", accBNum, accBIfsc, "Beta"))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID beneficiaryId = UUID.fromString(
                objectMapper.readTree(benResult.getResponse().getContentAsString()).path("data").path("id").asText()
        );

        mockMvc.perform(post("/api/beneficiaries")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateBeneficiaryRequest("Customer Beta", accBNum, accBIfsc, "Beta"))))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/beneficiaries/" + beneficiaryId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Transfer 5,000 from Customer A to Customer B
        String idemKey = "xfer-" + UUID.randomUUID();
        TransferRequest transferReq = new TransferRequest(
                accAId, null, beneficiaryId, new BigDecimal("5000.00"), "E2E Transfer", "TRANSFER", null
        );
        MvcResult xfer1 = mockMvc.perform(post("/api/transactions/transfer")
                        .header("Authorization", "Bearer " + tokenA)
                        .header("Idempotency-Key", idemKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(transferReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.idempotentReplay").value(false))
                .andReturn();

        UUID txnId = UUID.fromString(
                objectMapper.readTree(xfer1.getResponse().getContentAsString()).path("data").path("id").asText()
        );

        // Repeat exact same Idempotency-Key -> replay without transferring again
        mockMvc.perform(post("/api/transactions/transfer")
                        .header("Authorization", "Bearer " + tokenA)
                        .header("Idempotency-Key", idemKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(transferReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.idempotentReplay").value(true))
                .andExpect(jsonPath("$.data.id").value(txnId.toString()));

        // Reuse same Idempotency-Key with DIFFERENT amount -> 409 Conflict
        TransferRequest mismatchReq = new TransferRequest(
                accAId, null, beneficiaryId, new BigDecimal("999.00"), "Mismatch", "TRANSFER", null
        );
        mockMvc.perform(post("/api/transactions/transfer")
                        .header("Authorization", "Bearer " + tokenA)
                        .header("Idempotency-Key", idemKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mismatchReq)))
                .andExpect(status().isConflict());

        // Verify balances: A = 45,000, B = 25,000, Combined = 70,000
        BigDecimal balA = bankAccountRepository.findById(accAId).orElseThrow().getBalance();
        BigDecimal balB = bankAccountRepository.findById(accBId).orElseThrow().getBalance();
        assertThat(balA).isEqualByComparingTo("45000.00");
        assertThat(balB).isEqualByComparingTo("25000.00");
        assertThat(balA.add(balB)).isEqualByComparingTo("70000.00");

        // Verify balanced double-entry ledger entries for transfer
        List<LedgerEntry> entries = ledgerEntryRepository.findByTransactionIdWithAccount(txnId);
        assertThat(entries).hasSize(2);
        BigDecimal totalDebit = entries.stream()
                .filter(e -> e.getEntryType() == LedgerEntryType.DEBIT)
                .map(LedgerEntry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalCredit = entries.stream()
                .filter(e -> e.getEntryType() == LedgerEntryType.CREDIT)
                .map(LedgerEntry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(totalDebit).isEqualByComparingTo("5000.00");
        assertThat(totalCredit).isEqualByComparingTo("5000.00");

        // Verify Self-transfer, Zero amount, Negative amount, Invalid recipient, Daily limit, Insufficient balance
        mockMvc.perform(post("/api/transactions/transfer")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new TransferRequest(accAId, accANum, null, new BigDecimal("100.00"), "Self", "TRANSFER", null))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/transactions/transfer")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new TransferRequest(accAId, accBNum, null, BigDecimal.ZERO, "Zero", "TRANSFER", null))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/transactions/transfer")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new TransferRequest(accAId, accBNum, null, new BigDecimal("-50.00"), "Neg", "TRANSFER", null))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/transactions/transfer")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new TransferRequest(accAId, "99999999999999", null, new BigDecimal("100.00"), "Unknown", "TRANSFER", null))))
                .andExpect(status().isNotFound());

        // Daily limit on A is 40,000 and 5,000 was already used -> 36,000 must fail & record FAILED txn without altering balances
        mockMvc.perform(post("/api/transactions/transfer")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new TransferRequest(accAId, accBNum, null, new BigDecimal("36000.00"), "Limit exceed", "TRANSFER", null))))
                .andExpect(status().isBadRequest());

        // Insufficient balance (60,000 > 45,000)
        mockMvc.perform(post("/api/transactions/transfer")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new TransferRequest(accAId, accBNum, null, new BigDecimal("60000.00"), "Overdraw", "TRANSFER", null))))
                .andExpect(status().isBadRequest());

        // Balances must still be 45,000 and 25,000 after all failed attempts
        assertThat(bankAccountRepository.findById(accAId).orElseThrow().getBalance()).isEqualByComparingTo("45000.00");
        assertThat(bankAccountRepository.findById(accBId).orElseThrow().getBalance()).isEqualByComparingTo("25000.00");

        // Verify transaction history includes FAILED attempts and Customer Dashboard API returns real stats
        mockMvc.perform(get("/api/transactions/me?status=FAILED")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[?(@.status=='FAILED')]").exists());

        mockMvc.perform(get("/api/dashboard/customer")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalBalance").value(45000.00))
                .andExpect(jsonPath("$.data.savingsBalance").value(45000.00));

        // Isolation & RBAC checks: B cannot read A's account/ledger; LOAN_OFFICER cannot freeze/read admin accounts
        mockMvc.perform(get("/api/accounts/" + accAId).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/ledger/accounts/" + accAId).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/admin/accounts").header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isForbidden());

        // Admin freeze / unfreeze / close flow
        mockMvc.perform(post("/api/admin/accounts/" + accAId + "/freeze?reason=Audit")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FROZEN"));

        mockMvc.perform(post("/api/transactions/transfer")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new TransferRequest(accAId, accBNum, null, new BigDecimal("100.00"), "Frozen", "TRANSFER", null))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/admin/accounts/" + accAId + "/unfreeze")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        // Beneficiary delete & non-zero close rejection
        mockMvc.perform(delete("/api/beneficiaries/" + beneficiaryId).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/accounts/" + accAId + "/close").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isBadRequest());

        // Increase daily limit to withdraw remaining 45,000 and close account
        mockMvc.perform(patch("/api/accounts/" + accAId + "/limit")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateAccountLimitRequest(new BigDecimal("100000.00")))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/accounts/" + accAId + "/withdraw")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AccountDepositWithdrawBody(new BigDecimal("45000.00"), "Close out", "WITHDRAWAL", null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value(TransactionStatus.SUCCESS.name()));

        mockMvc.perform(post("/api/accounts/" + accAId + "/close").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"));
    }

    @Test
    void concurrentTransfersPreventDoubleSpendingAndDeadlocks() throws Exception {
        String u1Email = "conc1." + UUID.randomUUID().toString().substring(0, 8) + "@finova.local";
        String u2Email = "conc2." + UUID.randomUUID().toString().substring(0, 8) + "@finova.local";

        String t1 = registerVerifyKycAndLogin(u1Email, "Conc", "One", true);
        String t2 = registerVerifyKycAndLogin(u2Email, "Conc", "Two", true);

        User u1 = userRepository.findByEmailIgnoreCase(u1Email).orElseThrow();
        User u2 = userRepository.findByEmailIgnoreCase(u2Email).orElseThrow();

        JsonNode a1Node = createAccount(t1, AccountType.SAVINGS, new BigDecimal("100000.00"));
        JsonNode a2Node = createAccount(t2, AccountType.SAVINGS, new BigDecimal("100000.00"));
        UUID a1Id = UUID.fromString(a1Node.get("id").asText());
        String a1Num = a1Node.get("accountNumber").asText();
        UUID a2Id = UUID.fromString(a2Node.get("id").asText());
        String a2Num = a2Node.get("accountNumber").asText();

        transactionCoordinator.deposit(u1.getId(), new DepositWithdrawRequest(
                a1Id, new BigDecimal("10000.00"), "Seed A1", "DEPOSIT", "conc-seed-1"), null);
        transactionCoordinator.deposit(u2.getId(), new DepositWithdrawRequest(
                a2Id, new BigDecimal("10000.00"), "Seed A2", "DEPOSIT", "conc-seed-2"), null);

        // Fire 10 simultaneous bidirectional transfers (5 A1->A2 of 500, 5 A2->A1 of 300)
        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch startGate = new CountDownLatch(1);
        List<Callable<Boolean>> tasks = new ArrayList<>();

        for (int i = 0; i < 5; i++) {
            int idx = i;
            tasks.add(() -> {
                startGate.await();
                transactionCoordinator.transfer(u1.getId(), new TransferRequest(
                        a1Id, a2Num, null, new BigDecimal("500.00"), "Concurrent 1->2", "TRANSFER", "c12-" + idx
                ), null);
                return true;
            });
            tasks.add(() -> {
                startGate.await();
                transactionCoordinator.transfer(u2.getId(), new TransferRequest(
                        a2Id, a1Num, null, new BigDecimal("300.00"), "Concurrent 2->1", "TRANSFER", "c21-" + idx
                ), null);
                return true;
            });
        }

        List<Future<Boolean>> futures = new ArrayList<>();
        for (Callable<Boolean> task : tasks) {
            futures.add(pool.submit(task));
        }
        startGate.countDown();
        for (Future<Boolean> f : futures) {
            assertThat(f.get()).isTrue();
        }
        pool.shutdown();

        BankAccount a1After = bankAccountRepository.findById(a1Id).orElseThrow();
        BankAccount a2After = bankAccountRepository.findById(a2Id).orElseThrow();

        // A1: 10000 - 2500 + 1500 = 9000.00; A2: 10000 + 2500 - 1500 = 11000.00
        assertThat(a1After.getBalance()).isEqualByComparingTo("9000.00");
        assertThat(a2After.getBalance()).isEqualByComparingTo("11000.00");
        assertThat(a1After.getBalance().add(a2After.getBalance())).isEqualByComparingTo("20000.00");
    }

    private String registerVerifyKycAndLogin(String email, String first, String last, boolean verifyKyc) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest(first, last, email, "+919876543210", "FinovaTest@2026!"))))
                .andExpect(status().isCreated());

        if (verifyKyc) {
            User user = userRepository.findByEmailIgnoreCase(email).orElseThrow();
            user.setKycStatus(KycStatus.VERIFIED);
            userRepository.save(user);
        }
        return loginAndGetToken(email, "FinovaTest@2026!");
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }

    private JsonNode createAccount(String token, AccountType type, BigDecimal limit) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/accounts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAccountRequest(type, limit))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data");
    }
}

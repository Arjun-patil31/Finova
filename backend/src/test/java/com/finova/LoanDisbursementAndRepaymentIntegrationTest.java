package com.finova;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finova.account.AccountType;
import com.finova.account.dto.AccountDepositWithdrawBody;
import com.finova.account.dto.CreateAccountRequest;
import com.finova.auth.dto.LoginRequest;
import com.finova.auth.dto.RegisterRequest;
import com.finova.emi.EmiSchedulerService;
import com.finova.emi.dto.AutoDebitRequest;
import com.finova.emi.dto.EarlyCloseRequest;
import com.finova.emi.dto.PayEmiRequest;
import com.finova.ledger.LedgerEntry;
import com.finova.ledger.LedgerEntryRepository;
import com.finova.ledger.LedgerEntryType;
import com.finova.loan.dto.DisburseLoanRequest;
import com.finova.loan.dto.OfficerDecisionRequest;
import com.finova.loan.dto.SubmitLoanApplicationRequest;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LoanDisbursementAndRepaymentIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private LedgerEntryRepository ledgerEntryRepository;
    @Autowired
    private EmiSchedulerService emiSchedulerService;

    @Test
    void fullLoanDisbursementRepaymentSchedulerAndEarlyClosureWorks() throws Exception {
        String custEmail = "emiflow." + UUID.randomUUID().toString().substring(0, 8) + "@finova.local";
        String otherEmail = "emiother." + UUID.randomUUID().toString().substring(0, 8) + "@finova.local";

        String custToken = registerAndLogin(custEmail, "Riya", "Patel");
        String otherToken = registerAndLogin(otherEmail, "Sonia", "Das");
        String officerToken = loginAndGetToken("officer1@finova.local", "FinovaOfficer@2026!");
        String adminToken = loginAndGetToken("admin@finova.local", "FinovaAdmin@2026!");

        // 1. Verify customer KYC
        MockMultipartFile validPdf = new MockMultipartFile(
                "file", "kyc.pdf", "application/pdf", "%PDF-1.4\n%Finova Demo\n".getBytes(StandardCharsets.UTF_8)
        );
        MvcResult kycRes = mockMvc.perform(multipart("/api/kyc/documents")
                        .file(validPdf)
                        .param("category", "IDENTITY_PROOF")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isCreated())
                .andReturn();
        UUID kycDocId = UUID.fromString(objectMapper.readTree(kycRes.getResponse().getContentAsString()).path("data").path("id").asText());

        mockMvc.perform(post("/api/officer/kyc/" + kycDocId + "/verify")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk());

        // 2. Open ACTIVE bank account (initial balance 0.00)
        MvcResult accRes = mockMvc.perform(post("/api/accounts")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAccountRequest(AccountType.SAVINGS, new BigDecimal("100000.00")))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID accountId = UUID.fromString(objectMapper.readTree(accRes.getResponse().getContentAsString()).path("data").path("id").asText());

        // 3. Submit loan application (select Personal Loan or first active product using valid bounds)
        MvcResult prodRes = mockMvc.perform(get("/api/loans/products")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode products = objectMapper.readTree(prodRes.getResponse().getContentAsString()).path("data");
        JsonNode chosenProduct = products.get(0);
        for (JsonNode p : products) {
            if ("FINV_PERSONAL".equals(p.path("code").asText())) {
                chosenProduct = p;
                break;
            }
        }
        UUID productId = UUID.fromString(chosenProduct.path("id").asText());
        BigDecimal requestedAmount = new BigDecimal(chosenProduct.path("minAmount").asText())
                .max(new BigDecimal("60000.00"));
        int tenureMonths = Math.max(chosenProduct.path("minTenureMonths").asInt(6), 6);

        SubmitLoanApplicationRequest submitReq = new SubmitLoanApplicationRequest(
                productId, accountId, requestedAmount, tenureMonths,
                "Medical & emergency reserve", "SALARIED", "Finova Labs", 4,
                new BigDecimal("90000.00"), BigDecimal.ZERO, 790
        );
        MvcResult appRes = mockMvc.perform(post("/api/loans/applications")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitReq)))
                .andExpect(status().isCreated())
                .andReturn();
        UUID applicationId = UUID.fromString(objectMapper.readTree(appRes.getResponse().getContentAsString()).path("data").path("id").asText());

        // Verify & Approve
        mockMvc.perform(post("/api/officer/applications/" + applicationId + "/verify")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/officer/applications/" + applicationId + "/approve")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new OfficerDecisionRequest("Strong profile"))))
                .andExpect(status().isOk());

        // 4. Disburse loan & verify duplicate disbursement fails
        MvcResult disburseRes = mockMvc.perform(post("/api/officer/applications/" + applicationId + "/disburse")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new DisburseLoanRequest(accountId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andReturn();
        JsonNode loanData = objectMapper.readTree(disburseRes.getResponse().getContentAsString()).path("data");
        UUID loanId = UUID.fromString(loanData.path("id").asText());

        // Duplicate disbursement must fail with 409 Conflict
        mockMvc.perform(post("/api/officer/applications/" + applicationId + "/disburse")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict());

        // Verify account credited requestedAmount and active loan blocks account closure
        mockMvc.perform(get("/api/accounts/" + accountId)
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.balance").value(requestedAmount.doubleValue()));

        mockMvc.perform(post("/api/admin/accounts/" + accountId + "/close")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // Verify unauthorized customer cannot view or pay this loan
        mockMvc.perform(get("/api/emi/loans/" + loanId + "/schedule")
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());

        // 5. Inspect schedule and pay EMI #1 with idempotency
        MvcResult schedRes = mockMvc.perform(get("/api/emi/loans/" + loanId + "/schedule")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode scheduleArray = objectMapper.readTree(schedRes.getResponse().getContentAsString()).path("data");
        assertThat(scheduleArray).hasSize(tenureMonths);
        UUID emi1Id = UUID.fromString(scheduleArray.get(0).path("id").asText());
        LocalDate emi2DueDate = LocalDate.parse(scheduleArray.get(1).path("dueDate").asText());

        String payKey = "pay-emi1-" + UUID.randomUUID();
        MvcResult pay1Res = mockMvc.perform(post("/api/emi/loans/" + loanId + "/pay")
                        .header("Authorization", "Bearer " + custToken)
                        .header("Idempotency-Key", payKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PayEmiRequest(accountId, emi1Id, payKey))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.installmentNumber").value(1))
                .andExpect(jsonPath("$.data.idempotentReplay").value(false))
                .andReturn();
        UUID payTxnId = UUID.fromString(objectMapper.readTree(pay1Res.getResponse().getContentAsString()).path("data").path("transactionId").asText());

        // Assert double-entry ledger balance for EMI payment
        List<LedgerEntry> emiLedger = ledgerEntryRepository.findByTransactionIdWithAccount(payTxnId);
        BigDecimal debits = emiLedger.stream().filter(e -> e.getEntryType() == LedgerEntryType.DEBIT)
                .map(LedgerEntry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credits = emiLedger.stream().filter(e -> e.getEntryType() == LedgerEntryType.CREDIT)
                .map(LedgerEntry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(debits).isEqualByComparingTo(credits);

        // Idempotent replay must NOT double debit
        mockMvc.perform(post("/api/emi/loans/" + loanId + "/pay")
                        .header("Authorization", "Bearer " + custToken)
                        .header("Idempotency-Key", payKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PayEmiRequest(accountId, emi1Id, payKey))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.idempotentReplay").value(true));

        // Duplicate payment on already-paid EMI #1 with a new key must return 409 Conflict
        mockMvc.perform(post("/api/emi/loans/" + loanId + "/pay")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PayEmiRequest(accountId, emi1Id, "new-key-" + UUID.randomUUID()))))
                .andExpect(status().isConflict());

        // 6. Enable auto-debit and run scheduler sweep after EMI #2 due date -> marks overdue + auto-debits EMI #2
        mockMvc.perform(patch("/api/emi/loans/" + loanId + "/auto-debit")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AutoDebitRequest(true, accountId))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.autoDebitEnabled").value(true));

        EmiSchedulerService.SweepSummary sweep = emiSchedulerService.runDailyEmiSweep(emi2DueDate.plusDays(2));
        assertThat(sweep.overdueMarked()).isGreaterThanOrEqualTo(1);
        assertThat(sweep.autoDebitsSucceeded()).isGreaterThanOrEqualTo(1);

        // 7. Early loan closure quote, insufficient balance check, demo top-up, and settlement
        mockMvc.perform(get("/api/emi/loans/" + loanId + "/early-closure-quote")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.outstandingPrincipal").isNumber());

        // Without extra funds, remaining disbursed balance is slightly less than principal due to paid interest/penalty -> 400 Bad Request
        mockMvc.perform(post("/api/emi/loans/" + loanId + "/early-close")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EarlyCloseRequest(accountId, "close-fail-" + UUID.randomUUID()))))
                .andExpect(status().isBadRequest());

        // Deposit ₹10,000 demo funds so customer can cover interest/penalties and settle early closure
        mockMvc.perform(post("/api/accounts/" + accountId + "/deposit")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AccountDepositWithdrawBody(
                                new BigDecimal("10000.00"), "Top-up for loan early closure", "DEPOSIT", null))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/emi/loans/" + loanId + "/early-close")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EarlyCloseRequest(accountId, "close-" + UUID.randomUUID()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.paymentMode").value("EARLY_CLOSURE"));

        mockMvc.perform(get("/api/emi/loans/" + loanId)
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"))
                .andExpect(jsonPath("$.data.outstandingPrincipal").value(0));
    }

    private String registerAndLogin(String email, String firstName, String lastName) throws Exception {
        RegisterRequest reg = new RegisterRequest(firstName, lastName, email, "+91-9876543001", "FinovaTest@2026!");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated());
        return loginAndGetToken(email, "FinovaTest@2026!");
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("data").path("accessToken").asText();
    }
}

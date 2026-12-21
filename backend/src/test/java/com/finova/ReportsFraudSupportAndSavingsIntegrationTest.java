package com.finova;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finova.account.AccountType;
import com.finova.account.dto.AccountDepositWithdrawBody;
import com.finova.account.dto.CreateAccountRequest;
import com.finova.auth.dto.LoginRequest;
import com.finova.auth.dto.RegisterRequest;
import com.finova.fraud.FraudAlertStatus;
import com.finova.fraud.dto.ResolveFraudAlertRequest;
import com.finova.loan.dto.OfficerDecisionRequest;
import com.finova.loan.dto.SubmitLoanApplicationRequest;
import com.finova.savings.dto.SavingsDtos;
import com.finova.support.TicketCategory;
import com.finova.support.TicketPriority;
import com.finova.support.TicketStatus;
import com.finova.support.dto.SupportDtos;
import com.finova.transaction.dto.TransferRequest;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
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
class ReportsFraudSupportAndSavingsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void reportsFraudDetectionSupportAndSavingsWorkflowsWork() throws Exception {
        String custEmail = "phase56." + UUID.randomUUID().toString().substring(0, 8) + "@finova.local";
        String recvEmail = "recv56." + UUID.randomUUID().toString().substring(0, 8) + "@finova.local";

        String custToken = registerAndLogin(custEmail, "Meera", "Iyer");
        String recvToken = registerAndLogin(recvEmail, "Dev", "Kapoor");
        String officerToken = loginAndGetToken("officer1@finova.local", "FinovaOfficer@2026!");
        String adminToken = loginAndGetToken("admin@finova.local", "FinovaAdmin@2026!");

        // Verify KYC for both users and open ACTIVE accounts
        verifyKyc(custToken, officerToken);
        verifyKyc(recvToken, officerToken);

        UUID srcAccountId = createAccount(custToken);
        JsonNode recvAccNode = createAccountNode(recvToken);
        String recvAccountNum = recvAccNode.path("accountNumber").asText();

        // Deposit ₹95,000 and execute large transfer ₹80,000 (> 75,000 threshold -> triggers LARGE_TRANSFER fraud alert)
        mockMvc.perform(post("/api/accounts/" + srcAccountId + "/deposit")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AccountDepositWithdrawBody(
                                new BigDecimal("95000.00"), "Demo funding", "DEPOSIT", null))))
                .andExpect(status().isCreated());

        MvcResult transferRes = mockMvc.perform(post("/api/transactions/transfer")
                        .header("Authorization", "Bearer " + custToken)
                        .header("Idempotency-Key", "tr-large-" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TransferRequest(
                                srcAccountId, recvAccountNum, null, new BigDecimal("80000.00"),
                                "Large vendor settlement", "TRANSFER", null))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID txnId = UUID.fromString(objectMapper.readTree(transferRes.getResponse().getContentAsString()).path("data").path("id").asText());

        // 1. Verify Fraud Alert raised & Admin resolves it
        MvcResult fraudListRes = mockMvc.perform(get("/api/fraud/alerts?status=OPEN")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode alerts = objectMapper.readTree(fraudListRes.getResponse().getContentAsString()).path("data").path("content");
        UUID matchedAlertId = null;
        for (JsonNode a : alerts) {
            if ("LARGE_TRANSFER".equals(a.path("ruleCode").asText())
                    && txnId.toString().equals(a.path("transactionId").asText())) {
                matchedAlertId = UUID.fromString(a.path("id").asText());
                break;
            }
        }
        assertThat(matchedAlertId).isNotNull();

        mockMvc.perform(patch("/api/fraud/alerts/" + matchedAlertId + "/resolve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResolveFraudAlertRequest(
                                FraudAlertStatus.RESOLVED_SUSPICIOUS, "Verified simulated vendor transfer"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED_SUSPICIOUS"));

        // 2. Verify OpenPDF Reports & CSV Export + Ownership Protection
        byte[] stmtPdf = mockMvc.perform(get("/api/reports/accounts/" + srcAccountId + "/statement")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(stmtPdf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");

        byte[] receiptPdf = mockMvc.perform(get("/api/reports/transactions/" + txnId + "/receipt")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(receiptPdf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");

        byte[] csvBytes = mockMvc.perform(get("/api/reports/transactions/csv")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(csvBytes, StandardCharsets.UTF_8)).contains("ReferenceNumber,CreatedAtUTC");

        // Customer cannot download someone else's account statement or Admin summary PDF
        mockMvc.perform(get("/api/reports/accounts/" + srcAccountId + "/statement")
                        .header("Authorization", "Bearer " + recvToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/reports/admin/summary")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isForbidden());

        byte[] adminPdf = mockMvc.perform(get("/api/reports/admin/summary")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(adminPdf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");

        // 3. Loan Risk PDF & Approval Letter PDF
        MvcResult prodRes = mockMvc.perform(get("/api/loans/products")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk()).andReturn();
        JsonNode personalProd = objectMapper.readTree(prodRes.getResponse().getContentAsString()).path("data").get(0);
        for (JsonNode p : objectMapper.readTree(prodRes.getResponse().getContentAsString()).path("data")) {
            if ("FINV_PERSONAL".equals(p.path("code").asText())) {
                personalProd = p;
                break;
            }
        }
        MvcResult appRes = mockMvc.perform(post("/api/loans/applications")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SubmitLoanApplicationRequest(
                                UUID.fromString(personalProd.path("id").asText()),
                                srcAccountId,
                                new BigDecimal(personalProd.path("minAmount").asText()).max(new BigDecimal("50000.00")),
                                Math.max(personalProd.path("minTenureMonths").asInt(12), 12),
                                "Portfolio PDF verification", "SALARIED", "Finova", 3,
                                new BigDecimal("85000.00"), BigDecimal.ZERO, 780))))
                .andExpect(status().isCreated()).andReturn();
        UUID appId = UUID.fromString(objectMapper.readTree(appRes.getResponse().getContentAsString()).path("data").path("id").asText());

        mockMvc.perform(post("/api/officer/applications/" + appId + "/verify")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/officer/applications/" + appId + "/approve")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new OfficerDecisionRequest("Verified for report"))))
                .andExpect(status().isOk());

        byte[] riskPdf = mockMvc.perform(get("/api/reports/loans/applications/" + appId + "/risk-assessment")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(riskPdf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");

        byte[] approvalPdf = mockMvc.perform(get("/api/reports/loans/applications/" + appId + "/approval-letter")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(approvalPdf, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");

        // 4. Support Tickets & Rule-Based FAQ Assistant
        MvcResult ticketRes = mockMvc.perform(post("/api/support/tickets")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SupportDtos.CreateTicketRequest(
                                TicketCategory.ACCOUNT, "Statement inquiry", "Checking PDF download timestamps.", TicketPriority.LOW))))
                .andExpect(status().isCreated()).andReturn();
        UUID ticketId = UUID.fromString(objectMapper.readTree(ticketRes.getResponse().getContentAsString()).path("data").path("id").asText());

        mockMvc.perform(patch("/api/admin/support/tickets/" + ticketId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SupportDtos.AdminRespondTicketRequest(
                                TicketStatus.RESOLVED, "Statements use UTC timestamps."))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"));

        mockMvc.perform(post("/api/support/faq")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SupportDtos.FaqQueryRequest("How does KYC verification work?"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.topic").value("KYC Verification"));

        // 5. Savings Goals, Fixed Deposit & Virtual Card Controls
        MvcResult goalRes = mockMvc.perform(post("/api/goals")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SavingsDtos.CreateGoalRequest(
                                "Travel Reserve", new BigDecimal("20000.00"), srcAccountId, LocalDate.now().plusMonths(6)))))
                .andExpect(status().isCreated()).andReturn();
        UUID goalId = UUID.fromString(objectMapper.readTree(goalRes.getResponse().getContentAsString()).path("data").path("id").asText());

        mockMvc.perform(post("/api/goals/" + goalId + "/contribute")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SavingsDtos.ContributeGoalRequest(srcAccountId, new BigDecimal("2000.00")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.savedAmount").value(2000.00));

        MvcResult fdRes = mockMvc.perform(post("/api/fixed-deposits")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SavingsDtos.OpenFixedDepositRequest(
                                srcAccountId, new BigDecimal("5000.00"), 12))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andReturn();
        UUID fdId = UUID.fromString(objectMapper.readTree(fdRes.getResponse().getContentAsString()).path("data").path("id").asText());

        mockMvc.perform(post("/api/fixed-deposits/" + fdId + "/liquidate")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("BROKEN"));

        MvcResult cardRes = mockMvc.perform(post("/api/cards/issue")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SavingsDtos.IssueVirtualCardRequest(srcAccountId))))
                .andExpect(status().isCreated()).andReturn();
        UUID cardId = UUID.fromString(objectMapper.readTree(cardRes.getResponse().getContentAsString()).path("data").path("id").asText());

        mockMvc.perform(patch("/api/cards/" + cardId + "/controls")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SavingsDtos.UpdateVirtualCardRequest(
                                true, true, false, true, new BigDecimal("25000.00")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.frozen").value(true));
    }

    @Test
    void publicAssistantAndSpaRoutesAreAccessibleWithoutLogin() throws Exception {
        mockMvc.perform(post("/api/public/assistant")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SupportDtos.FaqQueryRequest("How is EMI calculated?"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.topic").value("EMI, Auto-Debit & Early Closure"))
                .andExpect(jsonPath("$.data.suggestedRoute").value("/dashboard/repayments"))
                .andExpect(jsonPath("$.data.suggestions").isArray());

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk());
    }

    private void verifyKyc(String custToken, String officerToken) throws Exception {
        MockMultipartFile validPdf = new MockMultipartFile(
                "file", "kyc.pdf", "application/pdf", "%PDF-1.4\n%Finova Demo\n".getBytes(StandardCharsets.UTF_8)
        );
        MvcResult kycRes = mockMvc.perform(multipart("/api/kyc/documents")
                        .file(validPdf)
                        .param("category", "IDENTITY_PROOF")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isCreated())
                .andReturn();
        UUID docId = UUID.fromString(objectMapper.readTree(kycRes.getResponse().getContentAsString()).path("data").path("id").asText());
        mockMvc.perform(post("/api/officer/kyc/" + docId + "/verify")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk());
    }

    private UUID createAccount(String token) throws Exception {
        return UUID.fromString(createAccountNode(token).path("id").asText());
    }

    private JsonNode createAccountNode(String token) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/accounts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateAccountRequest(AccountType.SAVINGS, new BigDecimal("100000.00")))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("data");
    }

    private String registerAndLogin(String email, String firstName, String lastName) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RegisterRequest(
                                firstName, lastName, email, "+91-9876543999", "FinovaTest@2026!"))))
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

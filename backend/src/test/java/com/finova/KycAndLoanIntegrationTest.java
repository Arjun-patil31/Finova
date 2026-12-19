package com.finova;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finova.auth.dto.LoginRequest;
import com.finova.auth.dto.RegisterRequest;
import com.finova.kyc.KycRejectRequest;
import com.finova.loan.LoanCategory;
import com.finova.loan.dto.OfficerDecisionRequest;
import com.finova.loan.dto.SaveLoanProductRequest;
import com.finova.loan.dto.SubmitLoanApplicationRequest;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class KycAndLoanIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void kycUploadOfficerVerificationAndLoanApprovalLifecycleWorks() throws Exception {
        String custEmail = "kycloan." + UUID.randomUUID().toString().substring(0, 8) + "@finova.local";
        String otherEmail = "othercust." + UUID.randomUUID().toString().substring(0, 8) + "@finova.local";

        String custToken = registerAndLogin(custEmail, "Neha", "Verma");
        String otherToken = registerAndLogin(otherEmail, "Other", "User");
        String officerToken = loginAndGetToken("officer1@finova.local", "FinovaOfficer@2026!");
        String adminToken = loginAndGetToken("admin@finova.local", "FinovaAdmin@2026!");

        // Reject spoofed PDF (invalid magic bytes)
        MockMultipartFile spoofedPdf = new MockMultipartFile(
                "file", "../../evil.pdf", "application/pdf", "NOT_A_PDF_PAYLOAD".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/kyc/documents")
                        .file(spoofedPdf)
                        .param("category", "IDENTITY_PROOF")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isBadRequest());

        // Upload valid sample PDF
        MockMultipartFile validPdf = new MockMultipartFile(
                "file", "sample-id.pdf", "application/pdf", "%PDF-1.4\n%Finova Demo KYC\n".getBytes(StandardCharsets.UTF_8)
        );
        MvcResult uploadRes = mockMvc.perform(multipart("/api/kyc/documents")
                        .file(validPdf)
                        .param("category", "IDENTITY_PROOF")
                        .param("documentNumberMasked", "DEMO-XXXX-1122")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andReturn();

        UUID kycDocId = UUID.fromString(
                objectMapper.readTree(uploadRes.getResponse().getContentAsString()).path("data").path("id").asText()
        );

        // Another customer cannot preview this KYC document
        mockMvc.perform(get("/api/kyc/documents/" + kycDocId + "/file")
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());

        // Customer cannot call officer KYC verify endpoint
        mockMvc.perform(post("/api/officer/kyc/" + kycDocId + "/verify")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isForbidden());

        // Officer verifies KYC -> customer profile becomes VERIFIED
        mockMvc.perform(post("/api/officer/kyc/" + kycDocId + "/verify")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("VERIFIED"));

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.kycStatus").value("VERIFIED"));

        // Browse loan products & submit Personal Loan application
        MvcResult prodRes = mockMvc.perform(get("/api/loans/products")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode personalProduct = objectMapper.readTree(prodRes.getResponse().getContentAsString()).path("data").get(0);
        UUID productId = UUID.fromString(personalProduct.get("id").asText());
        BigDecimal initialRate = new BigDecimal(personalProduct.get("annualInterestRate").asText());

        SubmitLoanApplicationRequest submitReq = new SubmitLoanApplicationRequest(
                productId, null, new BigDecimal("250000.00"), 24,
                "Home setup", "SALARIED", "Finova Labs", 4,
                new BigDecimal("90000.00"), new BigDecimal("5000.00"), 770
        );
        MvcResult appRes = mockMvc.perform(post("/api/loans/applications")
                        .header("Authorization", "Bearer " + custToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.riskAssessment.totalScore").isNumber())
                .andReturn();

        UUID appId = UUID.fromString(
                objectMapper.readTree(appRes.getResponse().getContentAsString()).path("data").path("id").asText()
        );

        // Invalid transition: cannot APPROVE directly from PENDING without VERIFIED
        mockMvc.perform(post("/api/officer/applications/" + appId + "/approve")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new OfficerDecisionRequest("Skip verify"))))
                .andExpect(status().isBadRequest());

        // Officer requests documents -> Customer uploads doc -> moves back to PENDING -> Officer verifies -> Approves
        mockMvc.perform(post("/api/officer/applications/" + appId + "/request-documents")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new OfficerDecisionRequest("Upload sample salary slip"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DOCUMENTS_REQUIRED"));

        MockMultipartFile incomePdf = new MockMultipartFile(
                "file", "salary.pdf", "application/pdf", "%PDF-1.4\n%Sample Income\n".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/loans/applications/" + appId + "/documents")
                        .file(incomePdf)
                        .param("documentType", "INCOME_PROOF")
                        .header("Authorization", "Bearer " + custToken))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/officer/applications/" + appId + "/verify")
                        .header("Authorization", "Bearer " + officerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("VERIFIED"));

        // Admin updates loan product rate -> existing application keeps its agreed snapshot rate
        SaveLoanProductRequest updateProductReq = new SaveLoanProductRequest(
                personalProduct.get("code").asText(),
                personalProduct.get("name").asText(),
                LoanCategory.valueOf(personalProduct.get("category").asText()),
                personalProduct.get("description").asText(),
                new BigDecimal(personalProduct.get("minAmount").asText()),
                new BigDecimal(personalProduct.get("maxAmount").asText()),
                initialRate.add(new BigDecimal("1.00")),
                new BigDecimal(personalProduct.get("minMonthlyIncome").asText()),
                personalProduct.get("minTenureMonths").asInt(),
                personalProduct.get("maxTenureMonths").asInt(),
                personalProduct.get("eligibilityRequirements").asText(),
                true
        );
        mockMvc.perform(put("/api/admin/loan-products/" + productId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateProductReq)))
                .andExpect(status().isOk());

        // Restore original rate cleanly
        SaveLoanProductRequest restoreReq = new SaveLoanProductRequest(
                updateProductReq.code(), updateProductReq.name(), updateProductReq.category(),
                updateProductReq.description(), updateProductReq.minAmount(), updateProductReq.maxAmount(),
                initialRate, updateProductReq.minMonthlyIncome(), updateProductReq.minTenureMonths(),
                updateProductReq.maxTenureMonths(), updateProductReq.eligibilityRequirements(), true
        );
        mockMvc.perform(put("/api/admin/loan-products/" + productId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(restoreReq)))
                .andExpect(status().isOk());

        MvcResult approvedRes = mockMvc.perform(post("/api/officer/applications/" + appId + "/approve")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new OfficerDecisionRequest("All criteria met"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"))
                .andReturn();

        BigDecimal agreedRate = new BigDecimal(
                objectMapper.readTree(approvedRes.getResponse().getContentAsString())
                        .path("data").path("agreedInterestRate").asText()
        );
        assertThat(agreedRate).isEqualByComparingTo(initialRate);

        // Cannot reject an already APPROVED application
        mockMvc.perform(post("/api/officer/applications/" + appId + "/reject")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new OfficerDecisionRequest("Too late"))))
                .andExpect(status().isBadRequest());

        // Verify KYC rejection flow updates unverified user's status
        String rejEmail = "kycrej." + UUID.randomUUID().toString().substring(0, 8) + "@finova.local";
        String rejToken = registerAndLogin(rejEmail, "Rej", "Cust");
        MockMultipartFile rejPdf = new MockMultipartFile(
                "file", "blurry.pdf", "application/pdf", "%PDF-1.4\n%Blurry\n".getBytes(StandardCharsets.UTF_8)
        );
        MvcResult rejUpload = mockMvc.perform(multipart("/api/kyc/documents")
                        .file(rejPdf)
                        .param("category", "ADDRESS_PROOF")
                        .header("Authorization", "Bearer " + rejToken))
                .andExpect(status().isCreated())
                .andReturn();
        UUID rejDocId = UUID.fromString(
                objectMapper.readTree(rejUpload.getResponse().getContentAsString()).path("data").path("id").asText()
        );

        mockMvc.perform(post("/api/officer/kyc/" + rejDocId + "/reject")
                        .header("Authorization", "Bearer " + officerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new KycRejectRequest("Document is unreadable"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("REJECTED"))
                .andExpect(jsonPath("$.data.customerKycStatus").value("REJECTED"));
    }

    private String registerAndLogin(String email, String first, String last) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest(first, last, email, "+919876543210", "FinovaTest@2026!"))))
                .andExpect(status().isCreated());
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
}

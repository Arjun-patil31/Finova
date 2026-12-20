package com.finova.report;

import com.finova.audit.AuditedAction;
import com.finova.common.ApiResponse;
import com.finova.security.FinovaUserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "Reports & Exports", description = "OpenPDF banking statements, loan letters, certificates & CSV transaction export")
public class ReportController {

    private final PdfReportService pdfReportService;

    public ReportController(PdfReportService pdfReportService) {
        this.pdfReportService = pdfReportService;
    }

    @GetMapping("/accounts/{accountId}/statement")
    @Operation(summary = "Download OpenPDF bank account statement")
    public ResponseEntity<byte[]> accountStatement(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID accountId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        boolean isAdmin = principal.getRoleNames().contains("ADMIN");
        byte[] pdf = pdfReportService.generateAccountStatementPdf(principal.getUserId(), isAdmin, accountId, from, to);
        return pdfResponse("finova-account-statement-" + accountId + ".pdf", pdf);
    }

    @GetMapping("/transactions/statement")
    @Operation(summary = "Download OpenPDF date-range transaction statement")
    public ResponseEntity<byte[]> transactionStatement(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @RequestParam(required = false) UUID accountId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        byte[] pdf = pdfReportService.generateTransactionStatementPdf(principal.getUserId(), accountId, from, to);
        return pdfResponse("finova-transaction-statement.pdf", pdf);
    }

    @GetMapping("/transactions/csv")
    @Operation(summary = "Export customer transactions as CSV")
    public ResponseEntity<byte[]> exportCsv(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @RequestParam(required = false) UUID accountId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        byte[] csv = pdfReportService.exportTransactionsCsv(principal.getUserId(), accountId, from, to);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("finova-transactions.csv").build().toString())
                .body(csv);
    }

    @GetMapping("/transactions/{transactionId}/receipt")
    @Operation(summary = "Download OpenPDF transaction receipt")
    public ResponseEntity<byte[]> transactionReceipt(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID transactionId
    ) {
        boolean isAdmin = principal.getRoleNames().contains("ADMIN");
        byte[] pdf = pdfReportService.generateTransactionReceiptPdf(principal.getUserId(), isAdmin, transactionId);
        return pdfResponse("finova-receipt-" + transactionId + ".pdf", pdf);
    }

    @GetMapping("/loans/applications/{applicationId}/approval-letter")
    @Operation(summary = "Download OpenPDF loan approval letter")
    public ResponseEntity<byte[]> approvalLetter(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID applicationId
    ) {
        boolean isStaff = isStaff(principal);
        byte[] pdf = pdfReportService.generateLoanApprovalLetterPdf(principal.getUserId(), isStaff, applicationId);
        return pdfResponse("finova-approval-letter-" + applicationId + ".pdf", pdf);
    }

    @GetMapping("/loans/applications/{applicationId}/risk-assessment")
    @Operation(summary = "Download OpenPDF credit risk assessment report")
    public ResponseEntity<byte[]> riskReport(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID applicationId
    ) {
        boolean isStaff = isStaff(principal);
        byte[] pdf = pdfReportService.generateRiskAssessmentReportPdf(principal.getUserId(), isStaff, applicationId);
        return pdfResponse("finova-risk-assessment-" + applicationId + ".pdf", pdf);
    }

    @GetMapping("/loans/{loanId}/schedule")
    @Operation(summary = "Download OpenPDF EMI repayment schedule")
    public ResponseEntity<byte[]> emiSchedulePdf(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID loanId
    ) {
        byte[] pdf = pdfReportService.generateEmiSchedulePdf(principal.getUserId(), isStaff(principal), loanId);
        return pdfResponse("finova-emi-schedule-" + loanId + ".pdf", pdf);
    }

    @GetMapping("/loans/{loanId}/repayment-statement")
    @Operation(summary = "Download OpenPDF loan repayment statement")
    public ResponseEntity<byte[]> repaymentStatementPdf(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID loanId
    ) {
        byte[] pdf = pdfReportService.generateLoanRepaymentStatementPdf(principal.getUserId(), isStaff(principal), loanId);
        return pdfResponse("finova-repayment-statement-" + loanId + ".pdf", pdf);
    }

    @GetMapping("/loans/{loanId}/closure-certificate")
    @Operation(summary = "Download OpenPDF loan closure certificate")
    public ResponseEntity<byte[]> closureCertificatePdf(
            @AuthenticationPrincipal FinovaUserPrincipal principal,
            @PathVariable UUID loanId
    ) {
        byte[] pdf = pdfReportService.generateLoanClosureCertificatePdf(principal.getUserId(), isStaff(principal), loanId);
        return pdfResponse("finova-loan-closure-" + loanId + ".pdf", pdf);
    }

    @GetMapping("/admin/summary")
    @PreAuthorize("hasRole('ADMIN')")
    @AuditedAction(action = "ADMIN_SUMMARY_REPORT_PDF", entityType = "REPORT")
    @Operation(summary = "Download OpenPDF administrative platform summary report")
    public ResponseEntity<byte[]> adminSummaryPdf() {
        byte[] pdf = pdfReportService.generateAdminSummaryReportPdf();
        return pdfResponse("finova-admin-summary.pdf", pdf);
    }

    private boolean isStaff(FinovaUserPrincipal principal) {
        return principal.getRoleNames().contains("LOAN_OFFICER") || principal.getRoleNames().contains("ADMIN");
    }

    private ResponseEntity<byte[]> pdfResponse(String filename, byte[] bytes) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .body(bytes);
    }
}

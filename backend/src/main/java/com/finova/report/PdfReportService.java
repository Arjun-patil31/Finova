package com.finova.report;

import com.finova.account.AccountStatus;
import com.finova.account.BankAccount;
import com.finova.account.BankAccountRepository;
import com.finova.admin.AdminUserService;
import com.finova.emi.EmiSchedule;
import com.finova.emi.EmiScheduleRepository;
import com.finova.emi.LoanPayment;
import com.finova.emi.LoanPaymentRepository;
import com.finova.exception.BadRequestException;
import com.finova.exception.ResourceNotFoundException;
import com.finova.loan.Loan;
import com.finova.loan.LoanApplication;
import com.finova.loan.LoanApplicationRepository;
import com.finova.loan.LoanApplicationStatus;
import com.finova.loan.LoanRepository;
import com.finova.loan.LoanStatus;
import com.finova.risk.RiskAssessment;
import com.finova.risk.RiskAssessmentRepository;
import com.finova.transaction.Transaction;
import com.finova.transaction.TransactionRepository;
import com.finova.transaction.TransactionType;
import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PdfReportService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter REF_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final BankAccountRepository bankAccountRepository;
    private final TransactionRepository transactionRepository;
    private final LoanApplicationRepository loanApplicationRepository;
    private final RiskAssessmentRepository riskAssessmentRepository;
    private final LoanRepository loanRepository;
    private final EmiScheduleRepository emiScheduleRepository;
    private final LoanPaymentRepository loanPaymentRepository;
    private final AdminUserService adminUserService;

    public PdfReportService(
            BankAccountRepository bankAccountRepository,
            TransactionRepository transactionRepository,
            LoanApplicationRepository loanApplicationRepository,
            RiskAssessmentRepository riskAssessmentRepository,
            LoanRepository loanRepository,
            EmiScheduleRepository emiScheduleRepository,
            LoanPaymentRepository loanPaymentRepository,
            AdminUserService adminUserService
    ) {
        this.bankAccountRepository = bankAccountRepository;
        this.transactionRepository = transactionRepository;
        this.loanApplicationRepository = loanApplicationRepository;
        this.riskAssessmentRepository = riskAssessmentRepository;
        this.loanRepository = loanRepository;
        this.emiScheduleRepository = emiScheduleRepository;
        this.loanPaymentRepository = loanPaymentRepository;
        this.adminUserService = adminUserService;
    }

    @Transactional(readOnly = true)
    public byte[] generateAccountStatementPdf(UUID requesterId, boolean isAdmin, UUID accountId, LocalDate fromDate, LocalDate toDate) {
        BankAccount account = bankAccountRepository.findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
        if (!isAdmin && !account.getUser().getId().equals(requesterId)) {
            throw new ResourceNotFoundException("Bank account not found");
        }

        List<Transaction> txns = filterTransactions(
                transactionRepository.findAllForUser(account.getUser().getId()), accountId, fromDate, toDate
        );

        String ref = generateDocRef("STMT");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Document doc = FinovaPdfHelper.openDocument(out, "Bank Account Statement", ref)) {
            Map<String, String> details = new LinkedHashMap<>();
            details.put("Account Holder", account.getUser().getFullName() + " (" + account.getUser().getEmail() + ")");
            details.put("Account Number", account.getAccountNumber());
            details.put("IFSC Code", account.getIfscCode());
            details.put("Account Type / Status", account.getAccountType() + " / " + account.getStatus());
            details.put("Current Balance", FinovaPdfHelper.formatInr(account.getBalance()));
            details.put("Daily Transfer Limit", FinovaPdfHelper.formatInr(account.getDailyTransferLimit()));
            details.put("Statement Period", formatRange(fromDate, toDate));
            FinovaPdfHelper.addKeyValueGrid(doc, details);

            FinovaPdfHelper.addSectionHeading(doc, "Account Transactions (" + txns.size() + ")");
            addTransactionsTable(doc, txns, accountId);
        }
        return out.toByteArray();
    }

    @Transactional(readOnly = true)
    public byte[] generateTransactionStatementPdf(UUID userId, UUID accountId, LocalDate fromDate, LocalDate toDate) {
        if (accountId != null) {
            bankAccountRepository.findByIdAndUserId(accountId, userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
        }
        List<Transaction> txns = filterTransactions(transactionRepository.findAllForUser(userId), accountId, fromDate, toDate);
        String ref = generateDocRef("TXNS");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Document doc = FinovaPdfHelper.openDocument(out, "Date-Range Transaction Statement", ref)) {
            Map<String, String> meta = new LinkedHashMap<>();
            meta.put("Customer ID", userId.toString());
            meta.put("Scope", accountId != null ? "Account " + accountId : "All Customer Accounts");
            meta.put("Period", formatRange(fromDate, toDate));
            meta.put("Total Transactions", String.valueOf(txns.size()));
            FinovaPdfHelper.addKeyValueGrid(doc, meta);
            addTransactionsTable(doc, txns, accountId);
        }
        return out.toByteArray();
    }

    @Transactional(readOnly = true)
    public byte[] exportTransactionsCsv(UUID userId, UUID accountId, LocalDate fromDate, LocalDate toDate) {
        if (accountId != null) {
            bankAccountRepository.findByIdAndUserId(accountId, userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Bank account not found"));
        }
        List<Transaction> txns = filterTransactions(transactionRepository.findAllForUser(userId), accountId, fromDate, toDate);
        StringBuilder sb = new StringBuilder();
        sb.append("ReferenceNumber,CreatedAtUTC,Type,Status,Category,Amount,Currency,SourceAccount,DestinationAccount,Description\n");
        for (Transaction t : txns) {
            sb.append(csvCell(t.getReferenceNumber())).append(',')
                    .append(csvCell(t.getCreatedAt().toString())).append(',')
                    .append(csvCell(t.getTransactionType().name())).append(',')
                    .append(csvCell(t.getStatus().name())).append(',')
                    .append(csvCell(t.getCategory())).append(',')
                    .append(t.getAmount().toPlainString()).append(',')
                    .append(csvCell(t.getCurrency())).append(',')
                    .append(csvCell(t.getSourceAccount() != null ? t.getSourceAccount().getAccountNumber() : "")).append(',')
                    .append(csvCell(t.getDestinationAccount() != null ? t.getDestinationAccount().getAccountNumber() : "")).append(',')
                    .append(csvCell(t.getDescription()))
                    .append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Transactional(readOnly = true)
    public byte[] generateTransactionReceiptPdf(UUID requesterId, boolean isAdmin, UUID transactionId) {
        Transaction txn = transactionRepository.findById(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));
        boolean ownsSource = txn.getSourceAccount() != null && txn.getSourceAccount().getUser().getId().equals(requesterId);
        boolean ownsDest = txn.getDestinationAccount() != null && txn.getDestinationAccount().getUser().getId().equals(requesterId);
        if (!isAdmin && !ownsSource && !ownsDest) {
            throw new ResourceNotFoundException("Transaction not found");
        }

        String ref = generateDocRef("RCPT");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Document doc = FinovaPdfHelper.openDocument(out, "Official Transaction Receipt", ref)) {
            Map<String, String> info = new LinkedHashMap<>();
            info.put("Transaction Reference", txn.getReferenceNumber());
            info.put("Transaction Type", txn.getTransactionType().name());
            info.put("Status", txn.getStatus().name());
            info.put("Amount", FinovaPdfHelper.formatInr(txn.getAmount()));
            info.put("Category", txn.getCategory());
            info.put("Source Account", txn.getSourceAccount() != null ? txn.getSourceAccount().getAccountNumber() : "SYSTEM / EXTERNAL");
            info.put("Destination Account", txn.getDestinationAccount() != null ? txn.getDestinationAccount().getAccountNumber() : "SYSTEM / EXTERNAL");
            info.put("Timestamp", FinovaPdfHelper.formatInstant(txn.getCreatedAt()));
            info.put("Description", txn.getDescription());
            if (txn.getFailureReason() != null) {
                info.put("Failure Reason", txn.getFailureReason());
            }
            FinovaPdfHelper.addKeyValueGrid(doc, info);
        }
        return out.toByteArray();
    }

    @Transactional(readOnly = true)
    public byte[] generateLoanApprovalLetterPdf(UUID requesterId, boolean isStaff, UUID applicationId) {
        LoanApplication app = loanApplicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));
        if (!isStaff && !app.getUser().getId().equals(requesterId)) {
            throw new ResourceNotFoundException("Loan application not found");
        }
        if (app.getStatus() != LoanApplicationStatus.APPROVED
                && app.getStatus() != LoanApplicationStatus.DISBURSED
                && app.getStatus() != LoanApplicationStatus.ACTIVE
                && app.getStatus() != LoanApplicationStatus.CLOSED) {
            throw new BadRequestException("Approval letter is only available once an application is APPROVED.");
        }

        String ref = generateDocRef("APPR");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Document doc = FinovaPdfHelper.openDocument(out, "Loan Approval Letter", ref)) {
            doc.add(new Paragraph(
                    "Dear " + app.getUser().getFullName() + ",\n\n"
                            + "We are pleased to confirm that your simulated loan application (" + app.getApplicationNumber()
                            + ") under Finova has been approved subject to the agreed terms below:",
                    FinovaPdfHelper.FONT_BODY
            ));
            Map<String, String> terms = new LinkedHashMap<>();
            terms.put("Application Number", app.getApplicationNumber());
            terms.put("Loan Product", app.getAgreedLoanName());
            terms.put("Approved Principal", FinovaPdfHelper.formatInr(app.getRequestedAmount()));
            terms.put("Agreed Interest Rate", app.getAgreedInterestRate() + "% p.a. (fixed snapshot)");
            terms.put("Tenure", app.getTenureMonths() + " months");
            terms.put("Current Lifecycle Status", app.getStatus().name());
            terms.put("Approved At", FinovaPdfHelper.formatInstant(app.getApprovedAt()));
            terms.put("Underwriting Notes", app.getDecisionReason());
            FinovaPdfHelper.addKeyValueGrid(doc, terms);
        }
        return out.toByteArray();
    }

    @Transactional(readOnly = true)
    public byte[] generateEmiSchedulePdf(UUID requesterId, boolean isStaff, UUID loanId) {
        Loan loan = loadAuthorizedLoan(requesterId, isStaff, loanId);
        List<EmiSchedule> schedules = emiScheduleRepository.findByLoanIdOrderByInstallmentNumberAsc(loanId);

        String ref = generateDocRef("SCHD");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Document doc = FinovaPdfHelper.openDocument(out, "EMI Repayment Schedule", ref)) {
            FinovaPdfHelper.addKeyValueGrid(doc, loanSummaryPairs(loan));
            FinovaPdfHelper.addSectionHeading(doc, "Amortization Installments (" + schedules.size() + ")");
            List<List<String>> rows = schedules.stream().map(s -> List.of(
                    "#" + s.getInstallmentNumber(),
                    s.getDueDate().toString(),
                    FinovaPdfHelper.formatInr(s.getEmiAmount()),
                    FinovaPdfHelper.formatInr(s.getPrincipalComponent()),
                    FinovaPdfHelper.formatInr(s.getInterestComponent()),
                    FinovaPdfHelper.formatInr(s.getPenaltyAmount()),
                    FinovaPdfHelper.formatInr(s.getClosingPrincipal()),
                    s.getStatus().name()
            )).toList();
            FinovaPdfHelper.addDataTable(
                    doc,
                    List.of("#", "Due Date", "EMI", "Principal", "Interest", "Penalty", "Closing Bal", "Status"),
                    rows,
                    new float[]{7f, 13f, 14f, 14f, 13f, 12f, 15f, 12f}
            );
        }
        return out.toByteArray();
    }

    @Transactional(readOnly = true)
    public byte[] generateLoanRepaymentStatementPdf(UUID requesterId, boolean isStaff, UUID loanId) {
        Loan loan = loadAuthorizedLoan(requesterId, isStaff, loanId);
        List<LoanPayment> payments = loanPaymentRepository.findByLoanIdWithDetails(loanId);

        String ref = generateDocRef("REPY");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Document doc = FinovaPdfHelper.openDocument(out, "Loan Repayment Statement", ref)) {
            FinovaPdfHelper.addKeyValueGrid(doc, loanSummaryPairs(loan));
            FinovaPdfHelper.addSectionHeading(doc, "Recorded Payments (" + payments.size() + ")");
            List<List<String>> rows = payments.stream().map(p -> List.of(
                    p.getPaymentReference(),
                    p.getPaymentMode().name(),
                    FinovaPdfHelper.formatInr(p.getPrincipalPaid()),
                    FinovaPdfHelper.formatInr(p.getInterestPaid()),
                    FinovaPdfHelper.formatInr(p.getPenaltyPaid()),
                    FinovaPdfHelper.formatInr(p.getTotalPaid()),
                    FinovaPdfHelper.formatInstant(p.getPaidAt())
            )).toList();
            FinovaPdfHelper.addDataTable(
                    doc,
                    List.of("Payment Ref", "Mode", "Principal", "Interest", "Penalty", "Total Paid", "Paid At"),
                    rows,
                    new float[]{18f, 15f, 13f, 13f, 11f, 14f, 16f}
            );
        }
        return out.toByteArray();
    }

    @Transactional(readOnly = true)
    public byte[] generateLoanClosureCertificatePdf(UUID requesterId, boolean isStaff, UUID loanId) {
        Loan loan = loadAuthorizedLoan(requesterId, isStaff, loanId);
        if (loan.getStatus() != LoanStatus.CLOSED) {
            throw new BadRequestException("Loan closure certificate is only generated once the loan is CLOSED.");
        }

        String ref = generateDocRef("CLOS");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Document doc = FinovaPdfHelper.openDocument(out, "Loan Closure Certificate", ref)) {
            doc.add(new Paragraph(
                    "This certifies that simulated Finova Loan Account " + loan.getLoanNumber() + " held by "
                            + loan.getUser().getFullName() + " has been repaid in full with zero remaining outstanding balance.",
                    FinovaPdfHelper.FONT_BODY
            ));
            Map<String, String> cert = loanSummaryPairs(loan);
            cert.put("Closure Type", loan.getClosureType() != null ? loan.getClosureType() : "NORMAL");
            cert.put("Closed At", FinovaPdfHelper.formatInstant(loan.getClosedAt()));
            FinovaPdfHelper.addKeyValueGrid(doc, cert);
        }
        return out.toByteArray();
    }

    @Transactional(readOnly = true)
    public byte[] generateRiskAssessmentReportPdf(UUID requesterId, boolean isStaff, UUID applicationId) {
        LoanApplication app = loanApplicationRepository.findByIdWithDetails(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));
        if (!isStaff && !app.getUser().getId().equals(requesterId)) {
            throw new ResourceNotFoundException("Loan application not found");
        }
        RiskAssessment risk = riskAssessmentRepository.findByLoanApplicationId(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Risk assessment not found for application"));

        String ref = generateDocRef("RISK");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Document doc = FinovaPdfHelper.openDocument(out, "Credit Risk Assessment Report", ref)) {
            Map<String, String> meta = new LinkedHashMap<>();
            meta.put("Application Number", app.getApplicationNumber());
            meta.put("Applicant", app.getUser().getFullName() + " (" + app.getUser().getEmail() + ")");
            meta.put("Loan Product & Amount", app.getAgreedLoanName() + " — " + FinovaPdfHelper.formatInr(app.getRequestedAmount()));
            meta.put("Total Risk Score", risk.getTotalScore() + " / 100 (" + risk.getRiskCategory() + ")");
            meta.put("Estimated Monthly EMI", FinovaPdfHelper.formatInr(risk.getEstimatedMonthlyEmi()));
            meta.put("Debt-to-Income Ratio", risk.getDebtToIncomeRatio().multiply(BigDecimal.valueOf(100)) + "%");
            meta.put("Disposable Monthly Income", FinovaPdfHelper.formatInr(risk.getRemainingDisposableIncome()));
            meta.put("Eligibility Recommendation", risk.getEligibilityRecommendation());
            FinovaPdfHelper.addKeyValueGrid(doc, meta);

            FinovaPdfHelper.addSectionHeading(doc, "100-Point Rule-Based Demonstration Scoring Breakdown");
            List<List<String>> rows = List.of(
                    List.of("Monthly Income", "25", String.valueOf(risk.getIncomeScore())),
                    List.of("Simulated Credit Score", "30", String.valueOf(risk.getCreditScorePoints())),
                    List.of("Employment Stability", "15", String.valueOf(risk.getEmploymentScore())),
                    List.of("Debt Obligations (DTI)", "20", String.valueOf(risk.getDebtRatioScore())),
                    List.of("Repayment History", "10", String.valueOf(risk.getRepaymentHistoryScore()))
            );
            FinovaPdfHelper.addDataTable(doc, List.of("Component", "Max Points", "Awarded Points"), rows, new float[]{50f, 25f, 25f});
            doc.add(new Paragraph("Contributing Factors: " + risk.getContributingFactors(), FinovaPdfHelper.FONT_MUTED));
        }
        return out.toByteArray();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public byte[] generateAdminSummaryReportPdf() {
        Map<String, Object> ov = adminUserService.getSystemOverview();
        String ref = generateDocRef("ADMN");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Document doc = FinovaPdfHelper.openDocument(out, "Administrative Platform Summary Report", ref)) {
            Map<String, String> kpis = new LinkedHashMap<>();
            kpis.put("Total Users / Customers", ov.get("totalUsers") + " / " + ov.get("totalCustomers"));
            kpis.put("Loan Officers / Admins", ov.get("totalLoanOfficers") + " / " + ov.get("totalAdmins"));
            kpis.put("Bank Accounts (Active / Frozen)", ov.get("activeBankAccounts") + " / " + ov.get("frozenBankAccounts"));
            kpis.put("Total Simulated Balances", FinovaPdfHelper.formatInr((BigDecimal) ov.get("totalSimulatedBalances")));
            kpis.put("Completed Transaction Volume", FinovaPdfHelper.formatInr((BigDecimal) ov.get("totalTransactionVolume")));
            kpis.put("Pending Loan Applications", String.valueOf(ov.get("pendingApplications")));
            kpis.put("Approved / Rejected Apps", ov.get("approvedLoans") + " / " + ov.get("rejectedLoans"));
            kpis.put("Active Loans", String.valueOf(ov.get("activeLoans")));
            kpis.put("Total Disbursed Principal", FinovaPdfHelper.formatInr((BigDecimal) ov.get("totalLoansDisbursed")));
            kpis.put("Outstanding Loan Principal", FinovaPdfHelper.formatInr((BigDecimal) ov.get("outstandingLoanAmount")));
            kpis.put("Overdue EMI Installments", String.valueOf(ov.get("overdueEmis")));
            kpis.put("Open Fraud Alerts", String.valueOf(ov.getOrDefault("openFraudAlerts", 0L)));
            FinovaPdfHelper.addKeyValueGrid(doc, kpis);

            FinovaPdfHelper.addSectionHeading(doc, "Recent Platform Transactions");
            List<Transaction> recent = transactionRepository.findAll(PageRequest.of(0, 15)).getContent();
            addTransactionsTable(doc, recent, null);
        }
        return out.toByteArray();
    }

    private void addTransactionsTable(Document doc, List<Transaction> txns, UUID focusAccountId) {
        List<List<String>> rows = txns.stream().map(t -> {
            String dir = focusAccountId == null
                    ? t.getTransactionType().name()
                    : (t.getDestinationAccount() != null && t.getDestinationAccount().getId().equals(focusAccountId) ? "CREDIT" : "DEBIT");
            return List.of(
                    t.getReferenceNumber(),
                    FinovaPdfHelper.formatInstant(t.getCreatedAt()),
                    dir,
                    t.getStatus().name(),
                    FinovaPdfHelper.formatInr(t.getAmount()),
                    t.getDescription() != null ? t.getDescription() : t.getCategory()
            );
        }).toList();
        FinovaPdfHelper.addDataTable(
                doc,
                List.of("Reference", "Date", "Type/Dir", "Status", "Amount", "Description"),
                rows,
                new float[]{19f, 18f, 13f, 10f, 16f, 24f}
        );
    }

    private Map<String, String> loanSummaryPairs(Loan loan) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("Loan Number", loan.getLoanNumber());
        map.put("Borrower", loan.getUser().getFullName() + " (" + loan.getUser().getEmail() + ")");
        map.put("Loan Product", loan.getLoanName());
        map.put("Sanctioned Principal", FinovaPdfHelper.formatInr(loan.getPrincipalAmount()));
        map.put("Interest Rate / Tenure", loan.getAnnualInterestRate() + "% / " + loan.getTenureMonths() + " months");
        map.put("Monthly EMI", FinovaPdfHelper.formatInr(loan.getMonthlyEmi()));
        map.put("Outstanding Principal", FinovaPdfHelper.formatInr(loan.getOutstandingPrincipal()));
        map.put("Total Principal / Interest Paid",
                FinovaPdfHelper.formatInr(loan.getTotalPrincipalPaid()) + " / " + FinovaPdfHelper.formatInr(loan.getTotalInterestPaid()));
        map.put("Loan Status", loan.getStatus().name());
        return map;
    }

    private Loan loadAuthorizedLoan(UUID requesterId, boolean isStaff, UUID loanId) {
        Loan loan = loanRepository.findByIdWithDetails(loanId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan not found"));
        if (!isStaff && !loan.getUser().getId().equals(requesterId)) {
            throw new ResourceNotFoundException("Loan not found");
        }
        return loan;
    }

    private List<Transaction> filterTransactions(List<Transaction> all, UUID accountId, LocalDate from, LocalDate to) {
        Instant fromTs = from != null ? from.atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        Instant toTs = to != null ? to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        List<Transaction> filtered = new ArrayList<>();
        for (Transaction t : all) {
            if (accountId != null) {
                boolean matchesSource = t.getSourceAccount() != null && t.getSourceAccount().getId().equals(accountId);
                boolean matchesDest = t.getDestinationAccount() != null && t.getDestinationAccount().getId().equals(accountId);
                if (!matchesSource && !matchesDest) {
                    continue;
                }
            }
            if (fromTs != null && t.getCreatedAt().isBefore(fromTs)) {
                continue;
            }
            if (toTs != null && !t.getCreatedAt().isBefore(toTs)) {
                continue;
            }
            filtered.add(t);
        }
        return filtered;
    }

    private String formatRange(LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return "All Recorded History";
        }
        return (from != null ? from.toString() : "Start") + " to " + (to != null ? to.toString() : "Present");
    }

    private String csvCell(String val) {
        if (val == null) {
            return "\"\"";
        }
        String safe = val;
        if (!safe.isEmpty() && ("=+-@".indexOf(safe.charAt(0)) >= 0)) {
            safe = "'" + safe;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }

    private String generateDocRef(String prefix) {
        return "FIN-" + prefix + "-" + REF_DATE_FMT.format(Instant.now()) + "-" + (100000 + RANDOM.nextInt(900000));
    }
}

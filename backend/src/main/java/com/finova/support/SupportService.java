package com.finova.support;

import com.finova.audit.AuditOutcome;
import com.finova.audit.AuditService;
import com.finova.audit.AuditedAction;
import com.finova.exception.ResourceNotFoundException;
import com.finova.notification.NotificationService;
import com.finova.support.dto.SupportDtos;
import com.finova.user.User;
import com.finova.user.UserRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupportService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter REF_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final SupportTicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public SupportService(
            SupportTicketRepository ticketRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional
    @AuditedAction(action = "SUPPORT_TICKET_CREATE", entityType = "SUPPORT_TICKET")
    public SupportDtos.SupportTicketResponse createTicket(UUID userId, SupportDtos.CreateTicketRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        SupportTicket ticket = new SupportTicket();
        ticket.setTicketNumber("SUP-" + REF_DATE_FMT.format(Instant.now()) + "-" + (100000 + RANDOM.nextInt(900000)));
        ticket.setUser(user);
        ticket.setCategory(req.category());
        ticket.setSubject(req.subject().trim());
        ticket.setDescription(req.description().trim());
        ticket.setPriority(req.priority() != null ? req.priority() : TicketPriority.MEDIUM);
        ticket.setStatus(TicketStatus.OPEN);

        SupportTicket saved = ticketRepository.save(ticket);
        notificationService.createNotification(
                userId,
                "Support Ticket Created",
                "Ticket " + saved.getTicketNumber() + " (" + saved.getSubject() + ") has been logged.",
                "GENERAL"
        );
        return SupportDtos.SupportTicketResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<SupportDtos.SupportTicketResponse> listMyTickets(UUID userId) {
        return ticketRepository.findByUserIdWithUser(userId).stream()
                .map(SupportDtos.SupportTicketResponse::from)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public Page<SupportDtos.SupportTicketResponse> listAllTickets(TicketStatus status, Pageable pageable) {
        return ticketRepository.findAllByOptionalStatus(status, pageable)
                .map(SupportDtos.SupportTicketResponse::from);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public SupportDtos.SupportTicketResponse respondToTicket(
            UUID ticketId, UUID adminId, String adminEmail, SupportDtos.AdminRespondTicketRequest req
    ) {
        SupportTicket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Support ticket not found"));

        ticket.setStatus(req.status());
        ticket.setAdminResponse(req.adminResponse().trim());
        ticket.setAssignedAdminId(adminId);
        if (req.status() == TicketStatus.RESOLVED || req.status() == TicketStatus.CLOSED) {
            ticket.setResolvedAt(Instant.now());
        }
        SupportTicket saved = ticketRepository.save(ticket);

        notificationService.createNotification(
                saved.getUser().getId(),
                "Support Ticket Updated (" + saved.getTicketNumber() + ")",
                "Status changed to " + saved.getStatus() + ": " + saved.getAdminResponse(),
                "GENERAL"
        );
        auditService.record(
                adminId,
                adminEmail,
                "SUPPORT_TICKET_UPDATE",
                "SUPPORT_TICKET",
                saved.getId().toString(),
                AuditOutcome.SUCCESS,
                "Updated ticket " + saved.getTicketNumber() + " to " + saved.getStatus(),
                null
        );
        return SupportDtos.SupportTicketResponse.from(saved);
    }

    /**
     * Intelligent rule-based AI banking FAQ assistant: answers Finova navigation,
     * banking, KYC, EMI, loan, and report questions safely without accessing customer
     * records or making financial decisions.
     */
    public SupportDtos.FaqAnswerResponse answerFaq(String rawQuestion) {
        String q = rawQuestion == null ? "" : rawQuestion.trim().toLowerCase();
        String topic;
        String answer;
        List<String> suggestions;
        String suggestedRoute = null;

        if (q.isEmpty() || q.matches("^(hi|hello|hey|help|start).*")) {
            topic = "Finova AI Assistant";
            answer = "Hello! I'm the Finova Banking Guide. I can help you open simulated Savings/Current accounts, verify sample KYC, calculate EMIs, understand our 100-point credit risk model, manage repayments, or export OpenPDF statements.";
            suggestions = List.of(
                    "How do I open a bank account?",
                    "How is my EMI calculated?",
                    "How does KYC verification work?",
                    "How do I download PDF statements?"
            );
        } else if (q.contains("kyc") || q.contains("document") || q.contains("verify")) {
            topic = "KYC Verification";
            answer = "Upload sample PDF, JPG, or PNG documents (up to 5 MB) on the KYC Verification page. "
                    + "Once a Loan Officer or Admin marks your KYC as VERIFIED, you can immediately open Savings/Current accounts and receive loan disbursements.";
            suggestions = List.of("How do I open a bank account?", "How do I apply for a loan?", "Are uploaded documents private?");
            suggestedRoute = "/dashboard/kyc";
        } else if (q.contains("account") || q.contains("savings") || q.contains("current") || q.contains("deposit") || q.contains("withdraw")) {
            topic = "Bank Accounts & Demo Funds";
            answer = "After KYC verification, open multiple Savings or Current accounts with instant account number and IFSC generation. "
                    + "You can add or withdraw simulated demo funds, freeze/unfreeze via Admin governance, and manage virtual debit card controls.";
            suggestions = List.of("How do transfers prevent duplicates?", "How do Savings Goals & FDs work?", "How does KYC verification work?");
            suggestedRoute = "/dashboard/accounts";
        } else if (q.contains("emi") || q.contains("auto") || q.contains("repay") || q.contains("close") || q.contains("early") || q.contains("overdue") || q.contains("penalty")) {
            topic = "EMI, Auto-Debit & Early Closure";
            answer = "Finova uses fixed-rate reducing-balance EMIs (EMI = P x R x (1+R)^N / ((1+R)^N - 1)) plus 0% interest support, adjusting the final installment so principal settles to exact 0.00. "
                    + "Under Repayments you can pay EMIs manually, toggle Auto-Debit consent, inspect overdue penalties, or request an Early Closure settlement quote.";
            suggestions = List.of("Open interactive EMI Calculator", "How is the 100-point risk score calculated?", "How do I download my EMI schedule PDF?");
            suggestedRoute = "/dashboard/repayments";
        } else if (q.contains("transfer") || q.contains("limit") || q.contains("frozen") || q.contains("beneficiar") || q.contains("ledger") || q.contains("idempoten")) {
            topic = "Transfers & Double-Entry Ledger";
            answer = "Internal transfers between ACTIVE Finova accounts run inside PostgreSQL ACID transactions with deterministic row locks, daily transfer limits, Idempotency-Key replay protection, and immutable double-entry ledger entries. "
                    + "Frozen or closed accounts cannot send or receive funds.";
            suggestions = List.of("How does fraud monitoring work?", "How do I export CSV or PDF receipts?", "How do I add a beneficiary?");
            suggestedRoute = "/dashboard/transfer";
        } else if (q.contains("risk") || q.contains("score") || q.contains("eligib") || q.contains("loan")) {
            topic = "Loans & 100-Point Risk Engine";
            answer = "Loan applications progress through PENDING -> VERIFIED -> APPROVED -> DISBURSED -> ACTIVE -> CLOSED. "
                    + "Our transparent demonstration scoring model evaluates Monthly Income (25), Credit Score (30), Employment Stability (15), DTI Obligations (20), and Repayment History (10) — final decisions always require a Loan Officer.";
            suggestions = List.of("How is my EMI calculated?", "What happens when a loan is disbursed?", "Check indicative loan eligibility");
            suggestedRoute = "/dashboard/loans";
        } else if (q.contains("pdf") || q.contains("statement") || q.contains("csv") || q.contains("receipt") || q.contains("report")) {
            topic = "Statements, OpenPDF & CSV Exports";
            answer = "Generate Finova-branded OpenPDF Bank Statements, Date-Range Transaction Statements, Official Transaction Receipts, Loan Approval Letters, EMI Schedules, Closure Certificates, and CSV exports anytime.";
            suggestions = List.of("Where can I raise a support ticket?", "How do Savings Goals & FDs work?");
            suggestedRoute = "/dashboard/statements";
        } else if (q.contains("goal") || q.contains("fd") || q.contains("fixed deposit") || q.contains("card") || q.contains("debit")) {
            topic = "Savings Goals, Fixed Deposits & Cards";
            answer = "Create savings goals funded from active accounts, book simulated quarterly-compounded Fixed Deposits (6.25%–7.35% p.a.), and issue Virtual Debit Cards with instant online, contactless, international, and freeze toggles.";
            suggestions = List.of("How do I change the UI color theme?", "How do I download PDF statements?");
            suggestedRoute = "/dashboard/goals";
        } else if (q.contains("fraud") || q.contains("security") || q.contains("audit") || q.contains("alert")) {
            topic = "Fraud Alerts & Security";
            answer = "Finova monitors large transfers, rapid outgoing transactions, daily limit breaches, failed transfer spikes, and repeated failed logins (with temporary lockout). Administrators review alerts and Spring AOP audit logs.";
            suggestions = List.of("How do transfers prevent duplicates?", "How do I raise a support ticket?");
        } else if (q.contains("theme") || q.contains("color") || q.contains("colour") || q.contains("dark")) {
            topic = "Theme & Appearance";
            answer = "You can switch between Dark/Light mode and choose from 4 fresh color palettes (Emerald Navy, Ocean Sapphire, Royal Violet, Sunset Gold) right from the header palette icon or Settings.";
            suggestions = List.of("Open Settings", "How do I open a bank account?");
            suggestedRoute = "/dashboard/settings";
        } else if (q.contains("admin") || q.contains("officer") || q.contains("role") || q.contains("staff")) {
            topic = "Admin & Loan Officer Access";
            answer = "Public sign-up always creates CUSTOMER accounts for security. In production, Admins/Loan Officers can be configured via optional bootstrap environment variables or created inside the Admin Portal under Users & Staff.";
            suggestions = List.of("How does KYC verification work?", "How do loans get approved?");
        } else if (q.contains("support") || q.contains("ticket") || q.contains("help") || q.contains("contact")) {
            topic = "Support Tickets";
            answer = "Raise a support ticket for account, transaction, KYC, or EMI questions from the Support page and track Admin responses in real time.";
            suggestions = List.of("How do I download PDF statements?", "How is my EMI calculated?");
            suggestedRoute = "/dashboard/support";
        } else {
            topic = "Finova Platform Guide";
            answer = "Finova is a simulated digital banking & loan management system. You can verify sample KYC, open accounts, transfer funds, apply for loans, calculate & repay EMIs, download OpenPDF reports, manage Savings Goals/FDs/Cards, or raise Support tickets.";
            suggestions = List.of(
                    "How do I open a bank account?",
                    "How is my EMI calculated?",
                    "How is the 100-point risk score calculated?",
                    "How do I download PDF statements?"
            );
        }

        return new SupportDtos.FaqAnswerResponse(
                topic,
                answer,
                suggestions,
                suggestedRoute,
                "Simulated AI Guide: Does not access your private banking records or make financial decisions."
        );
    }
}

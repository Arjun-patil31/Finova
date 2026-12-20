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
     * Rule-based banking FAQ assistant: answers general Finova platform questions only.
     * Never reads sensitive customer accounts or makes financial/underwriting decisions.
     */
    public SupportDtos.FaqAnswerResponse answerFaq(String rawQuestion) {
        String q = rawQuestion == null ? "" : rawQuestion.toLowerCase();
        String topic;
        String answer;
        if (q.contains("kyc") || q.contains("document") || q.contains("verify")) {
            topic = "KYC Verification";
            answer = "Upload fictional PDF, JPG, or PNG documents (max 5 MB) in KYC Verification. "
                    + "Once a Loan Officer or Admin marks your KYC as VERIFIED, you can open Savings or Current bank accounts and receive loan disbursements.";
        } else if (q.contains("emi") || q.contains("auto") || q.contains("repay") || q.contains("close") || q.contains("early")) {
            topic = "EMI & Loan Repayments";
            answer = "Finova uses fixed-rate reducing-balance EMIs (and supports 0%-interest promotional plans). "
                    + "Under Repayments you can pay EMIs manually, enable Auto-Debit consent, inspect your amortization schedule, or request an Early Closure quote.";
        } else if (q.contains("transfer") || q.contains("limit") || q.contains("frozen") || q.contains("beneficiar")) {
            topic = "Transfers & Accounts";
            answer = "Internal transfers between ACTIVE Finova accounts execute atomically with pessimistic row locks, double-entry ledger entries, "
                    + "daily transfer limits, and Idempotency-Key protection. Frozen or closed accounts cannot send or receive funds.";
        } else if (q.contains("risk") || q.contains("score") || q.contains("eligib") || q.contains("loan")) {
            topic = "Credit Risk & Loan Applications";
            answer = "Loans follow PENDING -> VERIFIED -> APPROVED -> DISBURSED -> ACTIVE -> CLOSED. "
                    + "Our demonstration 100-point Risk Engine scores monthly income, simulated credit score, employment stability, DTI ratio, and repayment history, "
                    + "while final approval is always decided by a Loan Officer.";
        } else if (q.contains("pdf") || q.contains("statement") || q.contains("csv") || q.contains("receipt")) {
            topic = "Statements, PDFs & Exports";
            answer = "Download OpenPDF Bank Statements, Date-Range Transaction Statements, Transaction Receipts, Loan Approval Letters, "
                    + "EMI Schedules, Closure Certificates, and CSV exports from the Statements and Transactions pages.";
        } else {
            topic = "Finova Platform Overview";
            answer = "Finova is a simulated digital banking & loan management system. You can open accounts after KYC, add demo funds, "
                    + "transfer money, apply for loans, manage EMIs, set Savings Goals, open Fixed Deposits, and raise Support Tickets.";
        }

        return new SupportDtos.FaqAnswerResponse(
                topic,
                answer,
                "FAQ Assistant Notice: Simulated guidance only — does not access customer records or make financial decisions."
        );
    }
}

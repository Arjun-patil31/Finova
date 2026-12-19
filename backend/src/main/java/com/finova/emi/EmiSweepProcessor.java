package com.finova.emi;

import com.finova.audit.AuditOutcome;
import com.finova.audit.AuditService;
import com.finova.notification.NotificationService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class EmiSweepProcessor {

    private final EmiScheduleRepository emiScheduleRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final EmiProperties emiProperties;

    public EmiSweepProcessor(
            EmiScheduleRepository emiScheduleRepository,
            NotificationService notificationService,
            AuditService auditService,
            EmiProperties emiProperties
    ) {
        this.emiScheduleRepository = emiScheduleRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.emiProperties = emiProperties;
    }

    @Transactional
    public int markDueAndSendReminders(LocalDate asOfDate) {
        LocalDate windowEnd = asOfDate.plusDays(Math.max(emiProperties.getDueWindowDays(), 0));
        List<EmiSchedule> upcoming = emiScheduleRepository.findUpcomingEnteringDueWindow(asOfDate, windowEnd);
        int count = 0;

        for (EmiSchedule item : upcoming) {
            item.setStatus(EmiStatus.DUE);
            if (!item.isReminderSent()) {
                item.setReminderSent(true);
                notificationService.createNotification(
                        item.getLoan().getUser().getId(),
                        "Upcoming EMI Reminder",
                        "EMI #" + item.getInstallmentNumber() + " for loan " + item.getLoan().getLoanNumber()
                                + " (₹" + item.getEmiAmount() + ") is due on " + item.getDueDate() + ".",
                        "LOAN"
                );
                notificationService.sendEmailSafely(
                        item.getLoan().getUser().getEmail(),
                        "Finova EMI Due Reminder - " + item.getLoan().getLoanNumber(),
                        "Installment #" + item.getInstallmentNumber() + " of ₹" + item.getEmiAmount() + " is due on " + item.getDueDate() + "."
                );
            }
            count++;
        }
        if (!upcoming.isEmpty()) {
            emiScheduleRepository.saveAll(upcoming);
        }
        return count;
    }

    @Transactional
    public int markOverdueAndApplyPenalties(LocalDate asOfDate) {
        List<EmiSchedule> pastDue = emiScheduleRepository.findPastDueInstallments(asOfDate);
        int count = 0;

        for (EmiSchedule item : pastDue) {
            item.setStatus(EmiStatus.OVERDUE);
            if (item.getPenaltyAmount().compareTo(BigDecimal.ZERO) == 0) {
                BigDecimal rate = emiProperties.getLatePenaltyRatePercent() != null
                        ? emiProperties.getLatePenaltyRatePercent()
                        : new BigDecimal("2.00");
                BigDecimal pctPenalty = item.getEmiAmount()
                        .multiply(rate)
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                BigDecimal minPenalty = emiProperties.getMinLatePenaltyAmount() != null
                        ? emiProperties.getMinLatePenaltyAmount().setScale(2, RoundingMode.HALF_UP)
                        : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                BigDecimal applied = pctPenalty.max(minPenalty);
                item.setPenaltyAmount(applied);

                notificationService.createNotification(
                        item.getLoan().getUser().getId(),
                        "Overdue EMI & Late Penalty",
                        "EMI #" + item.getInstallmentNumber() + " for loan " + item.getLoan().getLoanNumber()
                                + " is OVERDUE (due " + item.getDueDate() + "). Simulated penalty ₹" + applied + " applied.",
                        "LOAN"
                );
                auditService.record(
                        item.getLoan().getUser().getId(),
                        item.getLoan().getUser().getEmail(),
                        "EMI_OVERDUE_MARKED",
                        "EMI_SCHEDULE",
                        item.getId().toString(),
                        AuditOutcome.SUCCESS,
                        "Marked EMI #" + item.getInstallmentNumber() + " overdue for " + item.getLoan().getLoanNumber() + " with penalty ₹" + applied,
                        null
                );
            }
            count++;
        }
        if (!pastDue.isEmpty()) {
            emiScheduleRepository.saveAll(pastDue);
        }
        return count;
    }
}

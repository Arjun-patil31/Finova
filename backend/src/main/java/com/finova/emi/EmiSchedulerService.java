package com.finova.emi;

import com.finova.emi.dto.PayEmiRequest;
import com.finova.loan.Loan;
import com.finova.loan.LoanRepository;
import com.finova.notification.NotificationService;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class EmiSchedulerService {

    private static final Logger log = LoggerFactory.getLogger(EmiSchedulerService.class);

    private final EmiProperties emiProperties;
    private final EmiSweepProcessor sweepProcessor;
    private final LoanRepository loanRepository;
    private final EmiScheduleRepository emiScheduleRepository;
    private final LoanRepaymentService repaymentService;
    private final NotificationService notificationService;

    public EmiSchedulerService(
            EmiProperties emiProperties,
            EmiSweepProcessor sweepProcessor,
            LoanRepository loanRepository,
            EmiScheduleRepository emiScheduleRepository,
            LoanRepaymentService repaymentService,
            NotificationService notificationService
    ) {
        this.emiProperties = emiProperties;
        this.sweepProcessor = sweepProcessor;
        this.loanRepository = loanRepository;
        this.emiScheduleRepository = emiScheduleRepository;
        this.repaymentService = repaymentService;
        this.notificationService = notificationService;
    }

    @Scheduled(cron = "${finova.emi.scheduler-cron:0 */5 * * * *}")
    public void scheduledSweep() {
        if (!emiProperties.isSchedulerEnabled()) {
            return;
        }
        try {
            SweepSummary summary = runDailyEmiSweep(LocalDate.now(ZoneOffset.UTC));
            if (summary.remindersTriggered() > 0 || summary.overdueMarked() > 0
                    || summary.autoDebitsSucceeded() > 0 || summary.autoDebitsFailed() > 0) {
                log.info("EMI scheduled sweep completed: {}", summary);
            }
        } catch (Exception ex) {
            log.warn("EMI scheduled sweep encountered a non-fatal error: {}", ex.getMessage());
        }
    }

    public SweepSummary runDailyEmiSweep(LocalDate asOfDate) {
        int dueMarked = sweepProcessor.markDueAndSendReminders(asOfDate);
        int overdueMarked = sweepProcessor.markOverdueAndApplyPenalties(asOfDate);

        int autoSucceeded = 0;
        int autoFailed = 0;

        List<Loan> autoDebitLoans = loanRepository.findActiveAutoDebitLoans();
        for (Loan loan : autoDebitLoans) {
            List<EmiSchedule> unpaid = emiScheduleRepository.findUnpaidByLoanId(loan.getId());
            if (unpaid.isEmpty()) {
                continue;
            }
            EmiSchedule next = unpaid.get(0);
            if (!next.getDueDate().isAfter(asOfDate)) {
                String idempotencyKey = "AUTO-" + next.getId();
                try {
                    repaymentService.executeEmiPayment(
                            loan.getUser().getId(),
                            loan.getId(),
                            new PayEmiRequest(loan.getRepaymentAccount().getId(), next.getId(), idempotencyKey),
                            LoanPaymentMode.AUTO_DEBIT,
                            idempotencyKey
                    );
                    autoSucceeded++;
                } catch (Exception ex) {
                    autoFailed++;
                    notificationService.createNotification(
                            loan.getUser().getId(),
                            "Auto-Debit EMI Failed",
                            "Automatic EMI deduction failed for loan " + loan.getLoanNumber()
                                    + " (Installment #" + next.getInstallmentNumber() + "): " + ex.getMessage(),
                            "SECURITY"
                    );
                }
            }
        }

        return new SweepSummary(dueMarked, overdueMarked, autoSucceeded, autoFailed);
    }

    public record SweepSummary(
            int remindersTriggered,
            int overdueMarked,
            int autoDebitsSucceeded,
            int autoDebitsFailed
    ) {
    }
}

package com.finova.savings.dto;

import com.finova.savings.FixedDeposit;
import com.finova.savings.SavingsGoal;
import com.finova.savings.VirtualCard;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class SavingsDtos {

    private SavingsDtos() {
    }

    public record CreateGoalRequest(
            @NotBlank(message = "Goal name is required")
            @Size(min = 2, max = 120)
            String goalName,

            @NotNull(message = "Target amount is required")
            @DecimalMin(value = "100.00")
            BigDecimal targetAmount,

            UUID linkedAccountId,
            LocalDate targetDate
    ) {
    }

    public record ContributeGoalRequest(
            @NotNull(message = "Source bank account ID is required")
            UUID accountId,

            @NotNull(message = "Contribution amount is required")
            @DecimalMin(value = "10.00")
            @DecimalMax(value = "1000000.00")
            BigDecimal amount
    ) {
    }

    public record SavingsGoalResponse(
            UUID id,
            String goalName,
            UUID linkedAccountId,
            String linkedAccountNumber,
            BigDecimal targetAmount,
            BigDecimal savedAmount,
            LocalDate targetDate,
            String status,
            Instant createdAt
    ) {
        public static SavingsGoalResponse from(SavingsGoal g) {
            return new SavingsGoalResponse(
                    g.getId(),
                    g.getGoalName(),
                    g.getLinkedAccount() != null ? g.getLinkedAccount().getId() : null,
                    g.getLinkedAccount() != null ? g.getLinkedAccount().getAccountNumber() : null,
                    g.getTargetAmount(),
                    g.getSavedAmount(),
                    g.getTargetDate(),
                    g.getStatus(),
                    g.getCreatedAt()
            );
        }
    }

    public record OpenFixedDepositRequest(
            @NotNull(message = "Source bank account ID is required")
            UUID accountId,

            @NotNull(message = "Deposit principal is required")
            @DecimalMin(value = "1000.00")
            @DecimalMax(value = "5000000.00")
            BigDecimal principalAmount,

            @Min(value = 3)
            @Max(value = 120)
            int tenureMonths
    ) {
    }

    public record FixedDepositResponse(
            UUID id,
            String fdNumber,
            UUID sourceAccountId,
            String sourceAccountNumber,
            BigDecimal principalAmount,
            BigDecimal annualInterestRate,
            int tenureMonths,
            BigDecimal maturityAmount,
            LocalDate maturityDate,
            String status,
            Instant closedAt,
            Instant createdAt
    ) {
        public static FixedDepositResponse from(FixedDeposit fd) {
            return new FixedDepositResponse(
                    fd.getId(),
                    fd.getFdNumber(),
                    fd.getSourceAccount().getId(),
                    fd.getSourceAccount().getAccountNumber(),
                    fd.getPrincipalAmount(),
                    fd.getAnnualInterestRate(),
                    fd.getTenureMonths(),
                    fd.getMaturityAmount(),
                    fd.getMaturityDate(),
                    fd.getStatus(),
                    fd.getClosedAt(),
                    fd.getCreatedAt()
            );
        }
    }

    public record IssueVirtualCardRequest(
            @NotNull(message = "Bank account ID is required")
            UUID accountId
    ) {
    }

    public record UpdateVirtualCardRequest(
            boolean onlinePaymentsEnabled,
            boolean internationalEnabled,
            boolean contactlessEnabled,
            boolean frozen,
            @NotNull
            @DecimalMin("0.00")
            @DecimalMax("200000.00")
            BigDecimal dailyLimit
    ) {
    }

    public record VirtualCardResponse(
            UUID id,
            UUID bankAccountId,
            String accountNumber,
            String maskedCardNumber,
            String cardHolderName,
            String expiryMonthYear,
            boolean onlinePaymentsEnabled,
            boolean internationalEnabled,
            boolean contactlessEnabled,
            boolean frozen,
            BigDecimal dailyLimit
    ) {
        public static VirtualCardResponse from(VirtualCard c) {
            return new VirtualCardResponse(
                    c.getId(),
                    c.getBankAccount().getId(),
                    c.getBankAccount().getAccountNumber(),
                    c.getMaskedCardNumber(),
                    c.getCardHolderName(),
                    c.getExpiryMonthYear(),
                    c.isOnlinePaymentsEnabled(),
                    c.isInternationalEnabled(),
                    c.isContactlessEnabled(),
                    c.isFrozen(),
                    c.getDailyLimit()
            );
        }
    }
}

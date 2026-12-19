package com.finova.emi.dto;

import com.finova.common.EmiCalculatorUtils;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record EmiCalculationResponse(
        BigDecimal principal,
        BigDecimal annualInterestRate,
        int tenureMonths,
        BigDecimal monthlyEmi,
        BigDecimal totalInterestPayable,
        BigDecimal totalPayable,
        List<ScheduleItem> schedule
) {
    public static EmiCalculationResponse from(EmiCalculatorUtils.AmortizationPlan plan) {
        return new EmiCalculationResponse(
                plan.principal(),
                plan.annualInterestRate(),
                plan.tenureMonths(),
                plan.monthlyEmi(),
                plan.totalInterestPayable(),
                plan.totalPayable(),
                plan.schedule().stream().map(ScheduleItem::from).toList()
        );
    }

    public record ScheduleItem(
            int installmentNumber,
            LocalDate dueDate,
            BigDecimal openingPrincipal,
            BigDecimal emiAmount,
            BigDecimal principalComponent,
            BigDecimal interestComponent,
            BigDecimal closingPrincipal
    ) {
        public static ScheduleItem from(EmiCalculatorUtils.ScheduleLine line) {
            return new ScheduleItem(
                    line.installmentNumber(),
                    line.dueDate(),
                    line.openingPrincipal(),
                    line.emiAmount(),
                    line.principalComponent(),
                    line.interestComponent(),
                    line.closingPrincipal()
            );
        }
    }
}

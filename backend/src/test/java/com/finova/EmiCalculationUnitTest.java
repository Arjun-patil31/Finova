package com.finova;

import com.finova.common.EmiCalculatorUtils;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmiCalculationUnitTest {

    @Test
    void standardReducingBalanceEmiMatchesFormulaAndZerosFinalPrincipal() {
        EmiCalculatorUtils.AmortizationPlan plan = EmiCalculatorUtils.generateSchedule(
                new BigDecimal("1200000.00"),
                new BigDecimal("9.00"),
                48,
                LocalDate.of(2026, 2, 1)
        );

        assertThat(plan.monthlyEmi()).isEqualByComparingTo("29862.05");
        assertThat(plan.schedule()).hasSize(48);

        BigDecimal principalSum = plan.schedule().stream()
                .map(EmiCalculatorUtils.ScheduleLine::principalComponent)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(principalSum).isEqualByComparingTo("1200000.00");

        EmiCalculatorUtils.ScheduleLine last = plan.schedule().get(plan.schedule().size() - 1);
        assertThat(last.closingPrincipal()).isEqualByComparingTo("0.00");
        assertThat(plan.schedule().get(0).dueDate()).isEqualTo(LocalDate.of(2026, 2, 1));
        assertThat(last.dueDate()).isEqualTo(LocalDate.of(2030, 1, 1));
    }

    @Test
    void zeroInterestLoanHandlesRoundingDifferenceInFinalInstallment() {
        EmiCalculatorUtils.AmortizationPlan plan = EmiCalculatorUtils.generateSchedule(
                new BigDecimal("100000.00"),
                BigDecimal.ZERO,
                3,
                LocalDate.of(2026, 3, 1)
        );

        assertThat(plan.monthlyEmi()).isEqualByComparingTo("33333.33");
        assertThat(plan.totalInterestPayable()).isEqualByComparingTo("0.00");
        assertThat(plan.schedule()).hasSize(3);
        assertThat(plan.schedule().get(0).emiAmount()).isEqualByComparingTo("33333.33");
        assertThat(plan.schedule().get(1).emiAmount()).isEqualByComparingTo("33333.33");
        assertThat(plan.schedule().get(2).emiAmount()).isEqualByComparingTo("33333.34");
        assertThat(plan.schedule().get(2).closingPrincipal()).isEqualByComparingTo("0.00");
    }

    @Test
    void nonTerminatingTenureAdjustsFinalInstallmentToZeroPrincipal() {
        EmiCalculatorUtils.AmortizationPlan plan = EmiCalculatorUtils.generateSchedule(
                new BigDecimal("100000.00"),
                new BigDecimal("11.50"),
                7,
                LocalDate.of(2026, 4, 1)
        );

        BigDecimal totalPrincipal = plan.schedule().stream()
                .map(EmiCalculatorUtils.ScheduleLine::principalComponent)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertThat(totalPrincipal).isEqualByComparingTo("100000.00");
        assertThat(plan.schedule().get(6).closingPrincipal()).isEqualByComparingTo("0.00");
    }

    @Test
    void rejectsNonPositivePrincipalOrNegativeInterest() {
        assertThatThrownBy(() -> EmiCalculatorUtils.calculateMonthlyEmi(BigDecimal.ZERO, BigDecimal.TEN, 12))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> EmiCalculatorUtils.calculateMonthlyEmi(new BigDecimal("10000"), new BigDecimal("-1"), 12))
                .isInstanceOf(IllegalArgumentException.class);
    }
}

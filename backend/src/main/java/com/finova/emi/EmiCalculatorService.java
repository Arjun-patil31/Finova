package com.finova.emi;

import com.finova.common.EmiCalculatorUtils;
import com.finova.emi.dto.EmiCalculateRequest;
import com.finova.emi.dto.EmiCalculationResponse;
import org.springframework.stereotype.Service;

@Service
public class EmiCalculatorService {

    public EmiCalculationResponse calculate(EmiCalculateRequest req) {
        EmiCalculatorUtils.AmortizationPlan plan = EmiCalculatorUtils.generateSchedule(
                req.principal(),
                req.annualInterestRate(),
                req.tenureMonths(),
                req.firstDueDate()
        );
        return EmiCalculationResponse.from(plan);
    }
}

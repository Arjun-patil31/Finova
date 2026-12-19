package com.finova.risk;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RiskAssessmentRepository extends JpaRepository<RiskAssessment, UUID> {
    Optional<RiskAssessment> findByLoanApplicationId(UUID loanApplicationId);

    long countByRiskCategory(RiskCategory riskCategory);
}

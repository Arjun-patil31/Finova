package com.finova.loan;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanApplicationStatusHistoryRepository extends JpaRepository<LoanApplicationStatusHistory, UUID> {
    List<LoanApplicationStatusHistory> findByLoanApplicationIdOrderByCreatedAtAsc(UUID loanApplicationId);
}

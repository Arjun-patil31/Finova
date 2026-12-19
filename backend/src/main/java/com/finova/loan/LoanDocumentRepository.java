package com.finova.loan;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanDocumentRepository extends JpaRepository<LoanDocument, UUID> {
    List<LoanDocument> findByLoanApplicationIdOrderByCreatedAtDesc(UUID loanApplicationId);
}

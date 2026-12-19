package com.finova.loan;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanTypeRepository extends JpaRepository<LoanType, UUID> {
    List<LoanType> findByActiveTrueOrderByCategoryAsc();

    List<LoanType> findAllByOrderByCategoryAsc();

    Optional<LoanType> findByCode(String code);

    boolean existsByCodeIgnoreCase(String code);
}

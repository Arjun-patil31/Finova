package com.finova.savings;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FixedDepositRepository extends JpaRepository<FixedDeposit, UUID> {

    @Query("SELECT fd FROM FixedDeposit fd JOIN FETCH fd.sourceAccount WHERE fd.user.id = :userId ORDER BY fd.createdAt DESC")
    List<FixedDeposit> findByUserIdWithAccount(@Param("userId") UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT fd FROM FixedDeposit fd WHERE fd.id = :id AND fd.user.id = :userId")
    Optional<FixedDeposit> findByIdAndUserIdForUpdate(@Param("id") UUID id, @Param("userId") UUID userId);
}

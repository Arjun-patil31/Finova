package com.finova.savings;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VirtualCardRepository extends JpaRepository<VirtualCard, UUID> {

    @Query("SELECT c FROM VirtualCard c JOIN FETCH c.bankAccount ba WHERE c.user.id = :userId ORDER BY c.createdAt DESC")
    List<VirtualCard> findByUserIdWithAccount(@Param("userId") UUID userId);

    Optional<VirtualCard> findByBankAccountId(UUID bankAccountId);

    Optional<VirtualCard> findByIdAndUserId(UUID id, UUID userId);
}

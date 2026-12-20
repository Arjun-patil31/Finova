package com.finova.savings;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SavingsGoalRepository extends JpaRepository<SavingsGoal, UUID> {

    @Query("SELECT g FROM SavingsGoal g LEFT JOIN FETCH g.linkedAccount WHERE g.user.id = :userId ORDER BY g.createdAt DESC")
    List<SavingsGoal> findByUserIdWithAccount(@Param("userId") UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT g FROM SavingsGoal g WHERE g.id = :id AND g.user.id = :userId")
    Optional<SavingsGoal> findByIdAndUserIdForUpdate(@Param("id") UUID id, @Param("userId") UUID userId);
}

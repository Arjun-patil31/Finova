package com.finova.kyc;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface KycDocumentRepository extends JpaRepository<KycDocument, UUID> {

    @Query("SELECT k FROM KycDocument k JOIN FETCH k.user WHERE k.user.id = :userId ORDER BY k.submittedAt DESC")
    List<KycDocument> findByUserIdOrderBySubmittedAtDesc(@Param("userId") UUID userId);

    @Query(
            value = "SELECT k FROM KycDocument k JOIN FETCH k.user u WHERE (:status IS NULL OR k.status = :status) ORDER BY k.submittedAt DESC",
            countQuery = "SELECT COUNT(k) FROM KycDocument k WHERE (:status IS NULL OR k.status = :status)"
    )
    Page<KycDocument> findByOptionalStatus(@Param("status") KycDocumentStatus status, Pageable pageable);

    long countByStatus(KycDocumentStatus status);

    boolean existsByUserIdAndStatus(UUID userId, KycDocumentStatus status);
}

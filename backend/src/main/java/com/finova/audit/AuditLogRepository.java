package com.finova.audit;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {
    Page<AuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:outcome IS NULL OR a.outcome = :outcome)
              AND (LOWER(a.action) LIKE :pattern
                   OR LOWER(COALESCE(a.actorEmail, '')) LIKE :pattern
                   OR LOWER(a.description) LIKE :pattern
                   OR LOWER(a.entityType) LIKE :pattern)
            ORDER BY a.createdAt DESC
            """)
    Page<AuditLog> searchLogs(
            @Param("outcome") AuditOutcome outcome,
            @Param("pattern") String pattern,
            Pageable pageable
    );
}

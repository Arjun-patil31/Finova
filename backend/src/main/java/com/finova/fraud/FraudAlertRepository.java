package com.finova.fraud;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FraudAlertRepository extends JpaRepository<FraudAlert, UUID> {

    @Query(
            value = """
                    SELECT f FROM FraudAlert f
                    LEFT JOIN FETCH f.user u
                    LEFT JOIN FETCH f.transaction t
                    WHERE (:status IS NULL OR f.status = :status)
                      AND (:severity IS NULL OR f.severity = :severity)
                    ORDER BY f.createdAt DESC
                    """,
            countQuery = """
                    SELECT COUNT(f) FROM FraudAlert f
                    WHERE (:status IS NULL OR f.status = :status)
                      AND (:severity IS NULL OR f.severity = :severity)
                    """
    )
    Page<FraudAlert> findByFilters(
            @Param("status") FraudAlertStatus status,
            @Param("severity") FraudSeverity severity,
            Pageable pageable
    );

    long countByStatus(FraudAlertStatus status);
}

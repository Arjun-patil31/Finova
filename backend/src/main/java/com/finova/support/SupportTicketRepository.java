package com.finova.support;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SupportTicketRepository extends JpaRepository<SupportTicket, UUID> {

    @Query("""
            SELECT t FROM SupportTicket t
            JOIN FETCH t.user u
            WHERE t.user.id = :userId
            ORDER BY t.createdAt DESC
            """)
    List<SupportTicket> findByUserIdWithUser(@Param("userId") UUID userId);

    @Query(
            value = """
                    SELECT t FROM SupportTicket t
                    JOIN FETCH t.user u
                    WHERE (:status IS NULL OR t.status = :status)
                    ORDER BY t.createdAt DESC
                    """,
            countQuery = "SELECT COUNT(t) FROM SupportTicket t WHERE (:status IS NULL OR t.status = :status)"
    )
    Page<SupportTicket> findAllByOptionalStatus(@Param("status") TicketStatus status, Pageable pageable);

    long countByStatus(TicketStatus status);
}

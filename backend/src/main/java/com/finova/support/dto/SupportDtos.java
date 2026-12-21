package com.finova.support.dto;

import com.finova.support.SupportTicket;
import com.finova.support.TicketCategory;
import com.finova.support.TicketPriority;
import com.finova.support.TicketStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class SupportDtos {

    private SupportDtos() {
    }

    public record CreateTicketRequest(
            @NotNull(message = "Ticket category is required")
            TicketCategory category,

            @NotBlank(message = "Subject is required")
            @Size(min = 4, max = 150)
            String subject,

            @NotBlank(message = "Description is required")
            @Size(min = 10, max = 2000)
            String description,

            TicketPriority priority
    ) {
    }

    public record AdminRespondTicketRequest(
            @NotNull(message = "Status is required")
            TicketStatus status,

            @NotBlank(message = "Response message is required")
            @Size(max = 2000)
            String adminResponse
    ) {
    }

    public record SupportTicketResponse(
            UUID id,
            String ticketNumber,
            UUID userId,
            String customerName,
            String customerEmail,
            TicketCategory category,
            String subject,
            String description,
            TicketPriority priority,
            TicketStatus status,
            String adminResponse,
            Instant resolvedAt,
            Instant createdAt
    ) {
        public static SupportTicketResponse from(SupportTicket t) {
            return new SupportTicketResponse(
                    t.getId(),
                    t.getTicketNumber(),
                    t.getUser().getId(),
                    t.getUser().getFullName(),
                    t.getUser().getEmail(),
                    t.getCategory(),
                    t.getSubject(),
                    t.getDescription(),
                    t.getPriority(),
                    t.getStatus(),
                    t.getAdminResponse(),
                    t.getResolvedAt(),
                    t.getCreatedAt()
            );
        }
    }

    public record FaqQueryRequest(
            @NotBlank(message = "Question is required")
            @Size(max = 300)
            String question
    ) {
    }

    public record FaqAnswerResponse(
            String topic,
            String answer,
            java.util.List<String> suggestions,
            String suggestedRoute,
            String disclaimer
    ) {
    }
}

package com.opspilot.dto.response;

import com.opspilot.entity.enums.TicketPriority;
import com.opspilot.entity.enums.TicketStatus;

import java.time.Instant;

public record TicketResponse(
        Long id,
        String ticketNumber,
        String title,
        String description,
        Long categoryId,
        String categoryName,
        TicketPriority priority,
        TicketStatus status,
        Long requesterId,
        String requesterName,
        String requesterEmail,
        Long assignedAgentId,
        String assignedAgentName,
        String assignedAgentEmail,
        String resolutionSummary,
        Instant firstRespondedAt,
        Instant resolvedAt,
        Instant closedAt,
        int reopenedCount,
        int escalationLevel,
        Instant createdAt,
        Instant updatedAt
) {}

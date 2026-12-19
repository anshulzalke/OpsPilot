package com.opspilot.dto.response;

import com.opspilot.entity.enums.TicketStatus;

import java.time.Instant;

public record EscalationResponse(
        Long id,
        Long ticketId,
        String ticketNumber,
        int escalationLevel,
        String escalationReason,
        TicketStatus previousStatus,
        String triggeredBy,
        Long notifiedUserId,
        String notifiedUserName,
        String notificationResult,
        Instant escalatedAt
) {}

package com.opspilot.dto.response;

import com.opspilot.entity.enums.TicketStatus;

import java.time.Instant;

public record TicketStatusHistoryResponse(
        Long id,
        TicketStatus fromStatus,
        TicketStatus toStatus,
        Long changedById,
        String changedByName,
        String reason,
        Instant changedAt
) {}

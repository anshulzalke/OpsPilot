package com.opspilot.dto.response;

public record TicketSummaryResponse(
        long total,
        long open,
        long inProgress,
        long resolved,
        long closed,
        long unassigned
) {}

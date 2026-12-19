package com.opspilot.dto.request;

import com.opspilot.entity.enums.TicketStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateTicketStatusRequest(
        @NotNull(message = "Target status is required")
        TicketStatus status,

        @Size(max = 500)
        String reason,

        @Size(max = 4000)
        String resolutionSummary
) {}

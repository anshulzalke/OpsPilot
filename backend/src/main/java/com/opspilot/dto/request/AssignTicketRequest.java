package com.opspilot.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AssignTicketRequest(
        @NotNull(message = "Agent ID is required")
        Long agentId,

        @Size(max = 500)
        String reason
) {}

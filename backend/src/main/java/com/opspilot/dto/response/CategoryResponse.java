package com.opspilot.dto.response;

import com.opspilot.entity.enums.TicketPriority;

public record CategoryResponse(
        Long id,
        String name,
        String slug,
        String description,
        TicketPriority defaultPriority,
        boolean active
) {}

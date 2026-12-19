package com.opspilot.dto.request;

import com.opspilot.entity.enums.TicketPriority;
import jakarta.validation.constraints.Size;

public record UpdateTicketRequest(
        @Size(min = 4, max = 200, message = "Title must be between 4 and 200 characters")
        String title,

        @Size(min = 10, max = 5000, message = "Description must be between 10 and 5000 characters")
        String description,

        Long categoryId,

        TicketPriority priority
) {}

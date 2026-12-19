package com.opspilot.dto.request;

import com.opspilot.entity.enums.TicketPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTicketRequest(
        @NotBlank(message = "Ticket title is required")
        @Size(min = 4, max = 200, message = "Title must be between 4 and 200 characters")
        String title,

        @NotBlank(message = "Description is required")
        @Size(min = 10, max = 5000, message = "Description must be between 10 and 5000 characters")
        String description,

        @NotNull(message = "Category is required")
        Long categoryId,

        TicketPriority priority
) {}

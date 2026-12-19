package com.opspilot.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCommentRequest(
        @NotBlank(message = "Comment body is required")
        @Size(min = 1, max = 4000)
        String body,

        boolean internalNote
) {}

package com.opspilot.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120)
        String fullName,

        @Size(max = 100)
        String department,

        @Size(max = 100)
        String jobTitle,

        @Size(max = 30)
        String phone
) {}

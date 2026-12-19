package com.opspilot.dto.request;

import com.opspilot.entity.enums.RoleName;
import jakarta.validation.constraints.*;

public record AdminCreateUserRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120)
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        @Size(max = 180)
        String email,

        @NotBlank(message = "Initial password is required")
        @Size(min = 8, max = 72)
        String password,

        @NotNull(message = "Role is required")
        RoleName role,

        @Size(max = 100)
        String department,

        @Size(max = 100)
        String jobTitle,

        @Size(max = 30)
        String phone,

        Boolean agentAvailable,

        @Min(1)
        @Max(50)
        Integer maxActiveTickets
) {}

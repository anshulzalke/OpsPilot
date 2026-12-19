package com.opspilot.dto.request;

import com.opspilot.entity.enums.RoleName;
import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleRequest(
        @NotNull(message = "Role is required")
        RoleName role
) {}

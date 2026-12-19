package com.opspilot.dto.response;

import com.opspilot.entity.enums.RoleName;

import java.time.Instant;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        RoleName role,
        String department,
        String jobTitle,
        String phone,
        boolean active,
        boolean agentAvailable,
        int maxActiveTickets,
        Instant lastLoginAt,
        Instant createdAt
) {}

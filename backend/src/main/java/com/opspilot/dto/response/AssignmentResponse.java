package com.opspilot.dto.response;

import com.opspilot.entity.enums.AssignmentType;

import java.math.BigDecimal;
import java.time.Instant;

public record AssignmentResponse(
        Long id,
        Long ticketId,
        Long agentId,
        String agentName,
        String agentEmail,
        Long assignedById,
        String assignedByName,
        AssignmentType assignmentType,
        BigDecimal score,
        String reason,
        boolean active,
        Instant assignedAt,
        Instant unassignedAt
) {}

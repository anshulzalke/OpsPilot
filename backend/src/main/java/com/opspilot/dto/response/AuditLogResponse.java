package com.opspilot.dto.response;

import com.opspilot.entity.enums.AuditAction;

import java.time.Instant;

public record AuditLogResponse(
        Long id,
        Long actorId,
        String actorEmail,
        AuditAction action,
        String entityType,
        String entityId,
        String details,
        String ipAddress,
        Instant createdAt
) {}

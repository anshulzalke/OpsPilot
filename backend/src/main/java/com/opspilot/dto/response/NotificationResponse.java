package com.opspilot.dto.response;

import com.opspilot.entity.enums.NotificationType;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        Long ticketId,
        String ticketNumber,
        NotificationType type,
        String title,
        String message,
        boolean read,
        Instant readAt,
        boolean emailSent,
        Instant createdAt
) {}

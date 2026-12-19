package com.opspilot.dto.response;

import com.opspilot.entity.enums.RoleName;

import java.time.Instant;

public record CommentResponse(
        Long id,
        Long ticketId,
        Long authorId,
        String authorName,
        RoleName authorRole,
        String body,
        boolean internalNote,
        Instant createdAt
) {}

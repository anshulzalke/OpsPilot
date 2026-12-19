package com.opspilot.dto.response;

import java.time.Instant;

public record AttachmentResponse(
        Long id,
        Long ticketId,
        Long uploadedById,
        String uploadedByName,
        String originalFilename,
        String contentType,
        long fileSize,
        Instant createdAt
) {}

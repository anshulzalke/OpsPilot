package com.opspilot.dto.response;

import java.time.Instant;

public record SystemSettingResponse(
        String key,
        String value,
        String description,
        Instant updatedAt
) {}

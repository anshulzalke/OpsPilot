package com.opspilot.dto.response;

import com.opspilot.entity.enums.SlaStatus;

import java.time.Instant;

public record SlaTrackingResponse(
        Long id,
        Long ticketId,
        String ticketNumber,
        int responseTargetMinutes,
        int resolutionTargetMinutes,
        int warningThresholdPercent,
        Instant responseDueAt,
        Instant resolutionDueAt,
        Instant firstResponseAt,
        Instant resolvedAt,
        boolean responseWarningSent,
        boolean resolutionWarningSent,
        boolean responseBreached,
        boolean resolutionBreached,
        SlaStatus slaStatus,
        long totalPausedSeconds
) {}

package com.opspilot.dto.response;

public record SlaSummaryResponse(
        long totalTracked,
        long onTrack,
        long atRisk,
        long breached,
        long met,
        long paused,
        double compliancePercentage
) {}

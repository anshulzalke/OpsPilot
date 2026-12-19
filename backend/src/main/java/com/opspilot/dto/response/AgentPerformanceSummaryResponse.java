package com.opspilot.dto.response;

public record AgentPerformanceSummaryResponse(
        long totalAssigned,
        long activeAssigned,
        long resolvedCount,
        long closedCount,
        double avgResponseMinutes,
        double avgResolutionMinutes,
        double slaCompliancePercentage
) {}

package com.opspilot.dto.response;

import java.util.List;

public record AnalyticsDashboardResponse(
        long totalTickets,
        long openTickets,
        long inProgressTickets,
        long resolvedTickets,
        long closedTickets,
        long overdueTickets,
        double slaCompliancePercentage,
        double avgResponseMinutes,
        double avgResolutionMinutes,
        List<TimeSeriesPoint> ticketsOverTime,
        List<DistributionPoint> ticketsByPriority,
        List<DistributionPoint> ticketsByCategory,
        List<DistributionPoint> ticketsByStatus,
        List<AgentPerformancePoint> agentWorkloadAndPerformance,
        List<SlaTrendPoint> slaBreachTrends
) {
    public record TimeSeriesPoint(String date, long count) {}

    public record DistributionPoint(String name, long count) {}

    public record AgentPerformancePoint(
            Long agentId,
            String agentName,
            long activeWorkload,
            long resolvedCount,
            double avgResolutionMinutes
    ) {}

    public record SlaTrendPoint(String date, long total, long breached) {}
}

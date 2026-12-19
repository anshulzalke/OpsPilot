package com.opspilot.service;

import com.opspilot.dto.response.AgentPerformanceSummaryResponse;
import com.opspilot.dto.response.AnalyticsDashboardResponse;

import java.time.LocalDate;

public interface AnalyticsService {

    AnalyticsDashboardResponse getDashboardAnalytics(LocalDate fromDate, LocalDate toDate);

    AgentPerformanceSummaryResponse getAgentPerformance(Long agentId);
}

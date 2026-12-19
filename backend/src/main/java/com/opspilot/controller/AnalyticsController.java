package com.opspilot.controller;

import com.opspilot.dto.common.ApiResponse;
import com.opspilot.dto.response.AgentPerformanceSummaryResponse;
import com.opspilot.dto.response.AnalyticsDashboardResponse;
import com.opspilot.security.UserPrincipal;
import com.opspilot.service.AnalyticsService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<AnalyticsDashboardResponse>> getDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getDashboardAnalytics(fromDate, toDate)));
    }

    @GetMapping("/agent-me")
    @PreAuthorize("hasRole('AGENT')")
    public ResponseEntity<ApiResponse<AgentPerformanceSummaryResponse>> getMyAgentPerformance(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getAgentPerformance(principal.getId())));
    }
}

package com.opspilot.service.impl;

import com.opspilot.dto.response.AgentPerformanceSummaryResponse;
import com.opspilot.dto.response.AnalyticsDashboardResponse;
import com.opspilot.service.AnalyticsService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class AnalyticsServiceImpl implements AnalyticsService {

    private final JdbcTemplate jdbcTemplate;

    public AnalyticsServiceImpl(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional(readOnly = true)
    public AnalyticsDashboardResponse getDashboardAnalytics(LocalDate fromDate, LocalDate toDate) {
        LocalDate end = toDate != null ? toDate : LocalDate.now(ZoneOffset.UTC);
        LocalDate start = fromDate != null ? fromDate : end.minusDays(29);
        Timestamp fromTs = Timestamp.from(start.atStartOfDay().toInstant(ZoneOffset.UTC));
        Timestamp toTs = Timestamp.from(end.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC));

        long totalTickets = queryLong("""
                SELECT COUNT(*) FROM tickets
                WHERE created_at >= ? AND created_at < ?
                """, fromTs, toTs);

        long openTickets = queryLong("""
                SELECT COUNT(*) FROM tickets
                WHERE created_at >= ? AND created_at < ?
                  AND status IN ('OPEN', 'ASSIGNED', 'REOPENED')
                """, fromTs, toTs);

        long inProgressTickets = queryLong("""
                SELECT COUNT(*) FROM tickets
                WHERE created_at >= ? AND created_at < ?
                  AND status IN ('IN_PROGRESS', 'PENDING')
                """, fromTs, toTs);

        long resolvedTickets = queryLong("""
                SELECT COUNT(*) FROM tickets
                WHERE created_at >= ? AND created_at < ?
                  AND status = 'RESOLVED'
                """, fromTs, toTs);

        long closedTickets = queryLong("""
                SELECT COUNT(*) FROM tickets
                WHERE created_at >= ? AND created_at < ?
                  AND status = 'CLOSED'
                """, fromTs, toTs);

        long overdueTickets = queryLong("""
                SELECT COUNT(*) FROM sla_tracking st
                JOIN tickets t ON t.id = st.ticket_id
                WHERE t.created_at >= ? AND t.created_at < ?
                  AND t.status NOT IN ('RESOLVED', 'CLOSED', 'CANCELLED')
                  AND (st.sla_status = 'BREACHED' OR st.resolution_due_at < ?)
                """, fromTs, toTs, Timestamp.from(Instant.now()));

        long trackedCount = queryLong("""
                SELECT COUNT(*) FROM sla_tracking st
                JOIN tickets t ON t.id = st.ticket_id
                WHERE t.created_at >= ? AND t.created_at < ?
                """, fromTs, toTs);

        long breachedCount = queryLong("""
                SELECT COUNT(*) FROM sla_tracking st
                JOIN tickets t ON t.id = st.ticket_id
                WHERE t.created_at >= ? AND t.created_at < ?
                  AND (st.response_breached = 1 OR st.resolution_breached = 1)
                """, fromTs, toTs);

        double slaCompliancePct = trackedCount == 0
                ? 100.0
                : roundTwoDecimals(((double) (trackedCount - breachedCount) / trackedCount) * 100.0);

        double avgResponseMinutes = queryDouble("""
                SELECT COALESCE(AVG(TIMESTAMPDIFF(SECOND, created_at, first_responded_at) / 60.0), 0)
                FROM tickets
                WHERE created_at >= ? AND created_at < ?
                  AND first_responded_at IS NOT NULL
                """, fromTs, toTs);

        double avgResolutionMinutes = queryDouble("""
                SELECT COALESCE(AVG(TIMESTAMPDIFF(SECOND, created_at, resolved_at) / 60.0), 0)
                FROM tickets
                WHERE created_at >= ? AND created_at < ?
                  AND resolved_at IS NOT NULL
                """, fromTs, toTs);

        List<AnalyticsDashboardResponse.TimeSeriesPoint> overTime = jdbcTemplate.query("""
                SELECT DATE_FORMAT(created_at, '%Y-%m-%d') AS d, COUNT(*) AS cnt
                FROM tickets
                WHERE created_at >= ? AND created_at < ?
                GROUP BY d
                ORDER BY d ASC
                """, (rs, rowNum) -> new AnalyticsDashboardResponse.TimeSeriesPoint(
                rs.getString("d"), rs.getLong("cnt")), fromTs, toTs);

        List<AnalyticsDashboardResponse.DistributionPoint> byPriority = jdbcTemplate.query("""
                SELECT priority AS label, COUNT(*) AS cnt
                FROM tickets
                WHERE created_at >= ? AND created_at < ?
                GROUP BY priority
                ORDER BY cnt DESC
                """, (rs, rowNum) -> new AnalyticsDashboardResponse.DistributionPoint(
                rs.getString("label"), rs.getLong("cnt")), fromTs, toTs);

        List<AnalyticsDashboardResponse.DistributionPoint> byCategory = jdbcTemplate.query("""
                SELECT c.name AS label, COUNT(*) AS cnt
                FROM tickets t
                JOIN categories c ON c.id = t.category_id
                WHERE t.created_at >= ? AND t.created_at < ?
                GROUP BY c.id, c.name
                ORDER BY cnt DESC
                """, (rs, rowNum) -> new AnalyticsDashboardResponse.DistributionPoint(
                rs.getString("label"), rs.getLong("cnt")), fromTs, toTs);

        List<AnalyticsDashboardResponse.DistributionPoint> byStatus = jdbcTemplate.query("""
                SELECT status AS label, COUNT(*) AS cnt
                FROM tickets
                WHERE created_at >= ? AND created_at < ?
                GROUP BY status
                ORDER BY cnt DESC
                """, (rs, rowNum) -> new AnalyticsDashboardResponse.DistributionPoint(
                rs.getString("label"), rs.getLong("cnt")), fromTs, toTs);

        List<AnalyticsDashboardResponse.AgentPerformancePoint> agentPerf = jdbcTemplate.query("""
                SELECT u.id AS agent_id,
                       u.full_name AS agent_name,
                       SUM(CASE WHEN t.status IN ('ASSIGNED', 'IN_PROGRESS', 'PENDING', 'REOPENED') THEN 1 ELSE 0 END) AS active_cnt,
                       SUM(CASE WHEN t.status IN ('RESOLVED', 'CLOSED') THEN 1 ELSE 0 END) AS resolved_cnt,
                       COALESCE(AVG(CASE WHEN t.resolved_at IS NOT NULL
                            THEN TIMESTAMPDIFF(SECOND, t.created_at, t.resolved_at) / 60.0 END), 0) AS avg_res_min
                FROM users u
                JOIN roles r ON r.id = u.role_id
                LEFT JOIN tickets t ON t.assigned_agent_id = u.id
                    AND t.created_at >= ? AND t.created_at < ?
                WHERE r.name = 'AGENT' AND u.active = 1
                GROUP BY u.id, u.full_name
                ORDER BY resolved_cnt DESC, active_cnt ASC
                """, (rs, rowNum) -> new AnalyticsDashboardResponse.AgentPerformancePoint(
                rs.getLong("agent_id"),
                rs.getString("agent_name"),
                rs.getLong("active_cnt"),
                rs.getLong("resolved_cnt"),
                roundTwoDecimals(rs.getDouble("avg_res_min"))
        ), fromTs, toTs);

        List<AnalyticsDashboardResponse.SlaTrendPoint> slaTrends = jdbcTemplate.query("""
                SELECT DATE_FORMAT(t.created_at, '%Y-%m-%d') AS d,
                       COUNT(*) AS total_cnt,
                       SUM(CASE WHEN (st.response_breached = 1 OR st.resolution_breached = 1) THEN 1 ELSE 0 END) AS breached_cnt
                FROM sla_tracking st
                JOIN tickets t ON t.id = st.ticket_id
                WHERE t.created_at >= ? AND t.created_at < ?
                GROUP BY d
                ORDER BY d ASC
                """, (rs, rowNum) -> new AnalyticsDashboardResponse.SlaTrendPoint(
                rs.getString("d"),
                rs.getLong("total_cnt"),
                rs.getLong("breached_cnt")
        ), fromTs, toTs);

        return new AnalyticsDashboardResponse(
                totalTickets,
                openTickets,
                inProgressTickets,
                resolvedTickets,
                closedTickets,
                overdueTickets,
                slaCompliancePct,
                roundTwoDecimals(avgResponseMinutes),
                roundTwoDecimals(avgResolutionMinutes),
                overTime,
                byPriority,
                byCategory,
                byStatus,
                agentPerf,
                slaTrends
        );
    }

    @Override
    @Transactional(readOnly = true)
    public AgentPerformanceSummaryResponse getAgentPerformance(Long agentId) {
        long totalAssigned = queryLong("SELECT COUNT(*) FROM tickets WHERE assigned_agent_id = ?", agentId);
        long activeAssigned = queryLong("""
                SELECT COUNT(*) FROM tickets
                WHERE assigned_agent_id = ?
                  AND status IN ('ASSIGNED', 'IN_PROGRESS', 'PENDING', 'REOPENED')
                """, agentId);
        long resolvedCount = queryLong("SELECT COUNT(*) FROM tickets WHERE assigned_agent_id = ? AND status = 'RESOLVED'", agentId);
        long closedCount = queryLong("SELECT COUNT(*) FROM tickets WHERE assigned_agent_id = ? AND status = 'CLOSED'", agentId);

        double avgResponse = queryDouble("""
                SELECT COALESCE(AVG(TIMESTAMPDIFF(SECOND, created_at, first_responded_at) / 60.0), 0)
                FROM tickets
                WHERE assigned_agent_id = ? AND first_responded_at IS NOT NULL
                """, agentId);

        double avgResolution = queryDouble("""
                SELECT COALESCE(AVG(TIMESTAMPDIFF(SECOND, created_at, resolved_at) / 60.0), 0)
                FROM tickets
                WHERE assigned_agent_id = ? AND resolved_at IS NOT NULL
                """, agentId);

        long tracked = queryLong("""
                SELECT COUNT(*) FROM sla_tracking st
                JOIN tickets t ON t.id = st.ticket_id
                WHERE t.assigned_agent_id = ?
                """, agentId);
        long breached = queryLong("""
                SELECT COUNT(*) FROM sla_tracking st
                JOIN tickets t ON t.id = st.ticket_id
                WHERE t.assigned_agent_id = ?
                  AND (st.response_breached = 1 OR st.resolution_breached = 1)
                """, agentId);

        double compliance = tracked == 0 ? 100.0 : roundTwoDecimals(((double) (tracked - breached) / tracked) * 100.0);

        return new AgentPerformanceSummaryResponse(
                totalAssigned,
                activeAssigned,
                resolvedCount,
                closedCount,
                roundTwoDecimals(avgResponse),
                roundTwoDecimals(avgResolution),
                compliance
        );
    }

    private long queryLong(String sql, Object... args) {
        Long val = jdbcTemplate.queryForObject(sql, Long.class, args);
        return val != null ? val : 0L;
    }

    private double queryDouble(String sql, Object... args) {
        Double val = jdbcTemplate.queryForObject(sql, Double.class, args);
        return val != null ? val : 0.0;
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}

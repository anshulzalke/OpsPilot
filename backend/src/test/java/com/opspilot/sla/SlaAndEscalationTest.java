package com.opspilot.sla;

import com.opspilot.audit.AuditService;
import com.opspilot.entity.SlaPolicy;
import com.opspilot.entity.SlaTracking;
import com.opspilot.entity.Ticket;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.NotificationType;
import com.opspilot.entity.enums.SlaStatus;
import com.opspilot.entity.enums.TicketPriority;
import com.opspilot.mapper.SlaAndEscalationMapper;
import com.opspilot.notification.NotificationService;
import com.opspilot.repository.SlaPolicyRepository;
import com.opspilot.repository.SlaTrackingRepository;
import com.opspilot.repository.TicketRepository;
import com.opspilot.repository.UserRepository;
import com.opspilot.security.TicketAccessValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class SlaAndEscalationTest {

    @Mock private SlaPolicyRepository policyRepository;
    @Mock private SlaTrackingRepository trackingRepository;
    @Mock private TicketRepository ticketRepository;
    @Mock private UserRepository userRepository;
    @Mock private TicketAccessValidator accessValidator;
    @Mock private NotificationService notificationService;
    @Mock private AuditService auditService;

    private SlaDeadlineCalculator calculator;
    private SlaEngineServiceImpl slaEngine;

    @BeforeEach
    void setUp() {
        calculator = new UtcElapsedSlaDeadlineCalculator();
        slaEngine = new SlaEngineServiceImpl(
                policyRepository, trackingRepository, ticketRepository, userRepository,
                calculator, accessValidator, notificationService, auditService, new SlaAndEscalationMapper()
        );
    }

    @Test
    void calculatesDeadlinesAndDetectsWarningAndBreach() {
        Instant start = Instant.parse("2026-12-18T10:00:00Z");
        SlaPolicy critical = new SlaPolicy();
        critical.setPriority(TicketPriority.CRITICAL);
        critical.setResponseTargetMinutes(5);
        critical.setResolutionTargetMinutes(60);
        critical.setWarningThresholdPercent(75);

        Instant respDue = calculator.calculateDeadline(start, critical.getResponseTargetMinutes(), critical);
        Instant resDue = calculator.calculateDeadline(start, critical.getResolutionTargetMinutes(), critical);
        assertEquals(start.plus(5, ChronoUnit.MINUTES), respDue);
        assertEquals(start.plus(60, ChronoUnit.MINUTES), resDue);

        User agent = new User();
        agent.setId(2L);
        Ticket ticket = new Ticket();
        ticket.setId(100L);
        ticket.setTicketNumber("OPS-2026-00100");
        ticket.setTitle("Core DB down");
        ticket.setPriority(TicketPriority.CRITICAL);
        ticket.setAssignedAgent(agent);

        SlaTracking tracking = new SlaTracking();
        tracking.setTicket(ticket);
        tracking.setSlaPolicy(critical);
        tracking.setCreatedAt(start);
        tracking.setResponseDueAt(respDue);
        tracking.setResolutionDueAt(resDue);
        tracking.setSlaStatus(SlaStatus.ON_TRACK);

        // At 4 minutes (80% of 5m response window) -> AT_RISK warning
        boolean changedAt4m = slaEngine.evaluateAndNotify(tracking, start.plus(4, ChronoUnit.MINUTES));
        assertTrue(changedAt4m);
        assertTrue(tracking.isResponseWarningSent());
        assertEquals(SlaStatus.AT_RISK, tracking.getSlaStatus());
        verify(notificationService).notifyUser(eq(agent), eq(ticket), eq(NotificationType.SLA_WARNING), anyString(), anyString());

        // At 6 minutes -> response breached
        boolean changedAt6m = slaEngine.evaluateAndNotify(tracking, start.plus(6, ChronoUnit.MINUTES));
        assertTrue(changedAt6m);
        assertTrue(tracking.isResponseBreached());
        assertEquals(SlaStatus.BREACHED, tracking.getSlaStatus());
    }
}

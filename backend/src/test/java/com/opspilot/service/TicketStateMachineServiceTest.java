package com.opspilot.service;

import com.opspilot.entity.Ticket;
import com.opspilot.entity.TicketStatusHistory;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.RoleName;
import com.opspilot.entity.enums.TicketStatus;
import com.opspilot.exception.BusinessException;
import com.opspilot.repository.TicketStatusHistoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TicketStateMachineServiceTest {

    @Mock
    private TicketStatusHistoryRepository historyRepository;

    private TicketStateMachineService stateMachine;

    @BeforeEach
    void setUp() {
        stateMachine = new TicketStateMachineService(historyRepository);
    }

    @Test
    void allowsValidAgentResolutionWithSummaryAndRecordsHistory() {
        User agent = userWithId(2L);
        Ticket ticket = new Ticket();
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setRequester(userWithId(1L));
        ticket.setAssignedAgent(agent);

        stateMachine.transition(ticket, TicketStatus.RESOLVED, agent, RoleName.AGENT,
                "Issue fixed", "Restarted VPN gateway");

        assertEquals(TicketStatus.RESOLVED, ticket.getStatus());
        assertEquals("Restarted VPN gateway", ticket.getResolutionSummary());
        assertNotNull(ticket.getResolvedAt());
        verify(historyRepository).save(any(TicketStatusHistory.class));
    }

    @Test
    void rejectsResolvingWithoutSummary() {
        User agent = userWithId(2L);
        Ticket ticket = new Ticket();
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        ticket.setRequester(userWithId(1L));
        ticket.setAssignedAgent(agent);

        assertThrows(BusinessException.class, () ->
                stateMachine.transition(ticket, TicketStatus.RESOLVED, agent, RoleName.AGENT, "Done", "  "));
    }

    @Test
    void rejectsInvalidTransitionAndUnauthorizedEmployeeTransition() {
        User employee = userWithId(1L);
        Ticket ticket = new Ticket();
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setRequester(employee);

        assertThrows(BusinessException.class, () ->
                stateMachine.transition(ticket, TicketStatus.CLOSED, employee, RoleName.EMPLOYEE, "Close", null));

        assertThrows(AccessDeniedException.class, () ->
                stateMachine.transition(ticket, TicketStatus.IN_PROGRESS, employee, RoleName.EMPLOYEE, "Start", null));
    }

    private User userWithId(Long id) {
        User user = new User();
        user.setId(id);
        return user;
    }
}

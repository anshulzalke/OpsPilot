package com.opspilot.assignment;

import com.opspilot.entity.*;
import com.opspilot.entity.enums.RoleName;
import com.opspilot.entity.enums.TicketPriority;
import com.opspilot.repository.AgentSkillRepository;
import com.opspilot.repository.TicketRepository;
import com.opspilot.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SmartAssignmentEngineTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private AgentSkillRepository agentSkillRepository;
    @Mock
    private TicketRepository ticketRepository;

    private SmartAssignmentEngine engine;

    @BeforeEach
    void setUp() {
        engine = new SmartAssignmentEngine(userRepository, agentSkillRepository, ticketRepository);
    }

    @Test
    void selectsSkilledAgentOverGeneralistAndRespectsCapacity() {
        Category networkCat = new Category();
        networkCat.setId(10L);
        networkCat.setName("Network & VPN");

        Ticket ticket = new Ticket();
        ticket.setCategory(networkCat);
        ticket.setPriority(TicketPriority.CRITICAL);

        User specialist = buildAgent(1L, true, 10);
        User generalist = buildAgent(2L, true, 10);
        User maxedOut = buildAgent(3L, true, 2);

        when(userRepository.findByRoleNameAndActiveTrue(RoleName.AGENT))
                .thenReturn(List.of(generalist, maxedOut, specialist));
        when(ticketRepository.countActiveTicketsByAgentIds(anyCollection(), anyCollection()))
                .thenReturn(List.of(
                        new Object[]{1L, 3L},
                        new Object[]{2L, 0L},
                        new Object[]{3L, 2L}
                ));

        AgentSkill specialistSkill = new AgentSkill();
        specialistSkill.setAgent(specialist);
        specialistSkill.setCategory(networkCat);
        specialistSkill.setProficiencyLevel(5);

        AgentSkill maxedSkill = new AgentSkill();
        maxedSkill.setAgent(maxedOut);
        maxedSkill.setCategory(networkCat);
        maxedSkill.setProficiencyLevel(5);

        when(agentSkillRepository.findByCategoryId(10L))
                .thenReturn(List.of(specialistSkill, maxedSkill));

        Optional<SmartAssignmentEngine.AssignmentCandidate> result = engine.selectBestAgent(ticket);

        assertTrue(result.isPresent());
        assertEquals(1L, result.get().agent().getId());
        assertTrue(result.get().reason().contains("Skill match lvl 5"));
    }

    @Test
    void breaksExactTiesDeterministicallyByLowestAgentId() {
        Category cat = new Category();
        cat.setId(5L);
        Ticket ticket = new Ticket();
        ticket.setCategory(cat);
        ticket.setPriority(TicketPriority.MEDIUM);

        User agentB = buildAgent(20L, true, 10);
        User agentA = buildAgent(10L, true, 10);

        when(userRepository.findByRoleNameAndActiveTrue(RoleName.AGENT)).thenReturn(List.of(agentB, agentA));
        when(ticketRepository.countActiveTicketsByAgentIds(anyCollection(), anyCollection())).thenReturn(List.of());
        when(agentSkillRepository.findByCategoryId(5L)).thenReturn(List.of());

        Optional<SmartAssignmentEngine.AssignmentCandidate> result = engine.selectBestAgent(ticket);
        assertTrue(result.isPresent());
        assertEquals(10L, result.get().agent().getId());
    }

    @Test
    void returnsEmptyWhenNoAgentsAvailable() {
        Category cat = new Category();
        cat.setId(5L);
        Ticket ticket = new Ticket();
        ticket.setCategory(cat);
        ticket.setPriority(TicketPriority.LOW);

        User offlineAgent = buildAgent(1L, false, 10);
        when(userRepository.findByRoleNameAndActiveTrue(RoleName.AGENT)).thenReturn(List.of(offlineAgent));

        assertTrue(engine.selectBestAgent(ticket).isEmpty());
    }

    private User buildAgent(Long id, boolean available, int maxCapacity) {
        Role role = new Role();
        role.setName(RoleName.AGENT);
        User user = new User();
        user.setId(id);
        user.setRole(role);
        user.setActive(true);
        user.setAgentAvailable(available);
        user.setMaxActiveTickets(maxCapacity);
        return user;
    }
}

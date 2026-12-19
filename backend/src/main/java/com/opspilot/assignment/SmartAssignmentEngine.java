package com.opspilot.assignment;

import com.opspilot.entity.AgentSkill;
import com.opspilot.entity.Ticket;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.RoleName;
import com.opspilot.entity.enums.TicketPriority;
import com.opspilot.entity.enums.TicketStatus;
import com.opspilot.repository.AgentSkillRepository;
import com.opspilot.repository.TicketRepository;
import com.opspilot.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class SmartAssignmentEngine {

    private static final EnumSet<TicketStatus> ACTIVE_WORKLOAD_STATUSES = EnumSet.of(
            TicketStatus.ASSIGNED,
            TicketStatus.IN_PROGRESS,
            TicketStatus.PENDING,
            TicketStatus.REOPENED
    );

    private final UserRepository userRepository;
    private final AgentSkillRepository agentSkillRepository;
    private final TicketRepository ticketRepository;

    public SmartAssignmentEngine(
            UserRepository userRepository,
            AgentSkillRepository agentSkillRepository,
            TicketRepository ticketRepository
    ) {
        this.userRepository = userRepository;
        this.agentSkillRepository = agentSkillRepository;
        this.ticketRepository = ticketRepository;
    }

    @Transactional(readOnly = true)
    public Optional<AssignmentCandidate> selectBestAgent(Ticket ticket) {
        List<User> availableAgents = userRepository.findByRoleNameAndActiveTrue(RoleName.AGENT).stream()
                .filter(User::isAgentAvailable)
                .toList();

        if (availableAgents.isEmpty()) {
            return Optional.empty();
        }

        List<Long> agentIds = availableAgents.stream().map(User::getId).toList();
        Map<Long, Long> workloadMap = loadActiveWorkloads(agentIds);
        Map<Long, Integer> skillMap = agentSkillRepository.findByCategoryId(ticket.getCategory().getId()).stream()
                .collect(Collectors.toMap(
                        skill -> skill.getAgent().getId(),
                        AgentSkill::getProficiencyLevel,
                        Math::max
                ));

        List<AssignmentCandidate> candidates = new ArrayList<>();
        for (User agent : availableAgents) {
            long activeTickets = workloadMap.getOrDefault(agent.getId(), 0L);
            if (activeTickets >= agent.getMaxActiveTickets()) {
                continue;
            }
            int proficiency = skillMap.getOrDefault(agent.getId(), 0);
            double score = computeScore(proficiency, activeTickets, agent.getMaxActiveTickets(), ticket.getPriority());
            String reason = buildReason(proficiency, activeTickets, agent.getMaxActiveTickets(), score);
            candidates.add(new AssignmentCandidate(agent, BigDecimal.valueOf(score).setScale(2, RoundingMode.HALF_UP),
                    proficiency, activeTickets, reason));
        }

        if (candidates.isEmpty()) {
            return Optional.empty();
        }

        // Deterministic tie-breaking: highest score -> lowest active tickets -> highest proficiency -> lowest agent ID
        candidates.sort(Comparator
                .comparing(AssignmentCandidate::score).reversed()
                .thenComparingLong(AssignmentCandidate::activeWorkload)
                .thenComparing(Comparator.comparingInt(AssignmentCandidate::proficiency).reversed())
                .thenComparingLong(c -> c.agent().getId()));

        return Optional.of(candidates.get(0));
    }

    private Map<Long, Long> loadActiveWorkloads(List<Long> agentIds) {
        Map<Long, Long> result = new HashMap<>();
        for (Object[] row : ticketRepository.countActiveTicketsByAgentIds(agentIds, ACTIVE_WORKLOAD_STATUSES)) {
            Long agentId = (Long) row[0];
            Long count = (Long) row[1];
            result.put(agentId, count);
        }
        return result;
    }

    public double computeScore(int proficiency, long activeTickets, int maxActiveTickets, TicketPriority priority) {
        double skillMatchScore = proficiency > 0 ? 40.0 + (proficiency * 8.0) : 10.0;
        if (proficiency >= 4) {
            if (priority == TicketPriority.CRITICAL) {
                skillMatchScore += 10.0;
            } else if (priority == TicketPriority.HIGH) {
                skillMatchScore += 5.0;
            }
        }
        double capacityRatio = maxActiveTickets > 0 ? (double) activeTickets / maxActiveTickets : 1.0;
        double availabilityScore = 20.0 + Math.max(0.0, (1.0 - capacityRatio) * 15.0);
        double workloadPenalty = activeTickets * 4.0;
        return skillMatchScore + availabilityScore - workloadPenalty;
    }

    private String buildReason(int proficiency, long activeTickets, int maxCapacity, double score) {
        String skillLabel = proficiency > 0 ? "Skill match lvl " + proficiency : "Generalist fallback";
        return String.format("%s; workload %d/%d; score %.2f", skillLabel, activeTickets, maxCapacity, score);
    }

    public record AssignmentCandidate(
            User agent,
            BigDecimal score,
            int proficiency,
            long activeWorkload,
            String reason
    ) {}
}

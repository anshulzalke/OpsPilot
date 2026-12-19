package com.opspilot.service.impl;

import com.opspilot.assignment.SmartAssignmentEngine;
import com.opspilot.audit.AuditService;
import com.opspilot.dto.request.AssignTicketRequest;
import com.opspilot.dto.request.UpdateAgentSkillsRequest;
import com.opspilot.dto.response.AgentSkillResponse;
import com.opspilot.dto.response.AssignmentResponse;
import com.opspilot.dto.response.TicketResponse;
import com.opspilot.entity.*;
import com.opspilot.entity.enums.AssignmentType;
import com.opspilot.entity.enums.AuditAction;
import com.opspilot.entity.enums.RoleName;
import com.opspilot.entity.enums.TicketStatus;
import com.opspilot.exception.BusinessException;
import com.opspilot.exception.ResourceNotFoundException;
import com.opspilot.mapper.TicketMapper;
import com.opspilot.repository.*;
import com.opspilot.security.UserPrincipal;
import com.opspilot.service.AssignmentService;
import com.opspilot.service.TicketLifecycleHook;
import com.opspilot.service.TicketStateMachineService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

@Service
public class AssignmentServiceImpl implements AssignmentService {

    private static final EnumSet<TicketStatus> NON_ASSIGNABLE_STATUSES =
            EnumSet.of(TicketStatus.RESOLVED, TicketStatus.CLOSED, TicketStatus.CANCELLED);

    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final AgentSkillRepository agentSkillRepository;
    private final AssignmentRepository assignmentRepository;
    private final SmartAssignmentEngine smartAssignmentEngine;
    private final TicketStateMachineService stateMachineService;
    private final TicketMapper ticketMapper;
    private final AuditService auditService;
    private final List<TicketLifecycleHook> lifecycleHooks;

    public AssignmentServiceImpl(
            TicketRepository ticketRepository,
            UserRepository userRepository,
            CategoryRepository categoryRepository,
            AgentSkillRepository agentSkillRepository,
            AssignmentRepository assignmentRepository,
            SmartAssignmentEngine smartAssignmentEngine,
            TicketStateMachineService stateMachineService,
            TicketMapper ticketMapper,
            AuditService auditService,
            List<TicketLifecycleHook> lifecycleHooks
    ) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.agentSkillRepository = agentSkillRepository;
        this.assignmentRepository = assignmentRepository;
        this.smartAssignmentEngine = smartAssignmentEngine;
        this.stateMachineService = stateMachineService;
        this.ticketMapper = ticketMapper;
        this.auditService = auditService;
        this.lifecycleHooks = lifecycleHooks;
    }

    @Override
    @Transactional
    public Optional<AssignmentResponse> autoAssignInternal(Ticket ticket, User actor, String ipAddress) {
        Optional<SmartAssignmentEngine.AssignmentCandidate> candidateOpt = smartAssignmentEngine.selectBestAgent(ticket);
        if (candidateOpt.isEmpty()) {
            lifecycleHooks.forEach(hook -> hook.onTicketUnassignedNoAgent(ticket));
            return Optional.empty();
        }

        SmartAssignmentEngine.AssignmentCandidate candidate = candidateOpt.get();
        Assignment assignment = performAssignment(
                ticket,
                candidate.agent(),
                actor,
                AssignmentType.AUTO,
                candidate.score(),
                candidate.reason(),
                ipAddress
        );
        return Optional.of(ticketMapper.toAssignmentResponse(assignment));
    }

    @Override
    @Transactional
    public TicketResponse autoAssignTicket(Long ticketId, UserPrincipal principal, String ipAddress) {
        Ticket ticket = ticketRepository.findDetailById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        ensureAssignable(ticket);

        User actor = userRepository.findWithRoleById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        Optional<AssignmentResponse> assigned = autoAssignInternal(ticket, actor, ipAddress);
        if (assigned.isEmpty()) {
            throw new BusinessException("No eligible available agent found for automatic assignment", HttpStatus.CONFLICT);
        }
        return ticketMapper.toResponse(ticket);
    }

    @Override
    @Transactional
    public TicketResponse manualAssignTicket(Long ticketId, AssignTicketRequest request, UserPrincipal principal, String ipAddress) {
        Ticket ticket = ticketRepository.findDetailById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        ensureAssignable(ticket);

        User targetAgent = userRepository.findWithRoleById(request.agentId())
                .orElseThrow(() -> new ResourceNotFoundException("Target agent not found"));
        if (targetAgent.getRole().getName() != RoleName.AGENT || !targetAgent.isActive()) {
            throw new BusinessException("Selected user must be an active support agent", HttpStatus.BAD_REQUEST);
        }

        User actor = userRepository.findWithRoleById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Actor not found"));

        boolean isReassignment = ticket.getAssignedAgent() != null;
        AssignmentType type = isReassignment ? AssignmentType.REASSIGNMENT : AssignmentType.MANUAL;
        String reason = request.reason() != null && !request.reason().isBlank()
                ? request.reason().trim()
                : (isReassignment ? "Reassigned by administrator" : "Manually assigned by administrator");

        performAssignment(ticket, targetAgent, actor, type, null, reason, ipAddress);
        return ticketMapper.toResponse(ticket);
    }

    @Override
    @Transactional
    public TicketResponse claimTicket(Long ticketId, UserPrincipal principal, String ipAddress) {
        Ticket ticket = ticketRepository.findDetailById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        ensureAssignable(ticket);

        if (ticket.getAssignedAgent() != null) {
            throw new BusinessException("Ticket is already assigned to an agent", HttpStatus.CONFLICT);
        }

        User agent = userRepository.findWithRoleById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found"));
        if (agent.getRole().getName() != RoleName.AGENT || !agent.isActive()) {
            throw new BusinessException("Only active agents can claim tickets", HttpStatus.FORBIDDEN);
        }

        performAssignment(ticket, agent, agent, AssignmentType.MANUAL, null, "Claimed from unassigned queue", ipAddress);
        return ticketMapper.toResponse(ticket);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AssignmentResponse> getAssignmentHistory(Long ticketId, UserPrincipal principal) {
        if (!ticketRepository.existsById(ticketId)) {
            throw new ResourceNotFoundException("Ticket not found");
        }
        return assignmentRepository.findByTicketIdOrderByAssignedAtDesc(ticketId).stream()
                .map(ticketMapper::toAssignmentResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AgentSkillResponse> listAllAgentSkills() {
        return agentSkillRepository.findAllByOrderByAgentIdAsc().stream()
                .map(ticketMapper::toAgentSkillResponse)
                .toList();
    }

    @Override
    @Transactional
    public List<AgentSkillResponse> updateAgentSkills(Long agentId, UpdateAgentSkillsRequest request, Long actorId, String ipAddress) {
        User agent = userRepository.findWithRoleById(agentId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent not found"));
        if (agent.getRole().getName() != RoleName.AGENT) {
            throw new BusinessException("Skills can only be configured for AGENT users", HttpStatus.BAD_REQUEST);
        }

        agentSkillRepository.deleteByAgentId(agentId);
        agentSkillRepository.flush();

        for (UpdateAgentSkillsRequest.SkillEntry entry : request.skills()) {
            Category category = categoryRepository.findById(entry.categoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + entry.categoryId()));
            AgentSkill skill = new AgentSkill();
            skill.setAgent(agent);
            skill.setCategory(category);
            skill.setProficiencyLevel(entry.proficiencyLevel());
            agentSkillRepository.save(skill);
        }

        User actor = userRepository.findWithRoleById(actorId).orElse(null);
        auditService.log(actor, actor != null ? actor.getEmail() : null, AuditAction.ADMIN_ACTION,
                "AgentSkill", String.valueOf(agentId),
                "Updated skills for agent " + agent.getEmail() + " (" + request.skills().size() + " categories)", ipAddress);

        return agentSkillRepository.findByAgentId(agentId).stream()
                .map(ticketMapper::toAgentSkillResponse)
                .toList();
    }

    private Assignment performAssignment(
            Ticket ticket,
            User targetAgent,
            User actor,
            AssignmentType type,
            java.math.BigDecimal score,
            String reason,
            String ipAddress
    ) {
        Instant now = Instant.now();
        assignmentRepository.deactivateActiveForTicket(ticket.getId(), now);

        ticket.setAssignedAgent(targetAgent);
        if (ticket.getStatus() == TicketStatus.OPEN || ticket.getStatus() == TicketStatus.REOPENED) {
            stateMachineService.transition(ticket, TicketStatus.ASSIGNED, actor, RoleName.ADMIN, reason, null);
        } else if (type == AssignmentType.REASSIGNMENT && ticket.getStatus() == TicketStatus.IN_PROGRESS) {
            stateMachineService.transition(ticket, TicketStatus.ASSIGNED, actor, RoleName.ADMIN, reason, null);
        }
        ticketRepository.save(ticket);

        Assignment assignment = new Assignment();
        assignment.setTicket(ticket);
        assignment.setAgent(targetAgent);
        assignment.setAssignedBy(type == AssignmentType.AUTO ? null : actor);
        assignment.setAssignmentType(type);
        assignment.setScore(score);
        assignment.setReason(reason);
        assignment.setActive(true);
        Assignment saved = assignmentRepository.save(assignment);

        AuditAction auditAction = type == AssignmentType.REASSIGNMENT
                ? AuditAction.TICKET_REASSIGNED
                : AuditAction.TICKET_ASSIGNED;
        auditService.log(actor, actor != null ? actor.getEmail() : "system", auditAction,
                "Ticket", ticket.getTicketNumber(),
                String.format("%s to %s (%s)", type, targetAgent.getEmail(), reason), ipAddress);

        lifecycleHooks.forEach(hook -> hook.onTicketAssigned(ticket, targetAgent, type));
        return saved;
    }

    private void ensureAssignable(Ticket ticket) {
        if (NON_ASSIGNABLE_STATUSES.contains(ticket.getStatus())) {
            throw new BusinessException("Cannot assign a ticket in status " + ticket.getStatus(), HttpStatus.BAD_REQUEST);
        }
    }
}

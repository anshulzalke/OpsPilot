package com.opspilot.escalation;

import com.opspilot.audit.AuditService;
import com.opspilot.dto.common.PageResponse;
import com.opspilot.dto.request.UpdateEscalationRuleRequest;
import com.opspilot.dto.response.EscalationResponse;
import com.opspilot.dto.response.EscalationRuleResponse;
import com.opspilot.entity.*;
import com.opspilot.entity.enums.*;
import com.opspilot.exception.ResourceNotFoundException;
import com.opspilot.mapper.SlaAndEscalationMapper;
import com.opspilot.notification.NotificationService;
import com.opspilot.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.List;

@Service
public class EscalationEngineServiceImpl implements EscalationService {

    private static final EnumSet<TicketStatus> TERMINAL_STATUSES =
            EnumSet.of(TicketStatus.RESOLVED, TicketStatus.CLOSED, TicketStatus.CANCELLED);

    private final EscalationRuleRepository ruleRepository;
    private final EscalationRepository escalationRepository;
    private final SlaTrackingRepository trackingRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final SlaAndEscalationMapper mapper;

    public EscalationEngineServiceImpl(
            EscalationRuleRepository ruleRepository,
            EscalationRepository escalationRepository,
            SlaTrackingRepository trackingRepository,
            TicketRepository ticketRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            AuditService auditService,
            SlaAndEscalationMapper mapper
    ) {
        this.ruleRepository = ruleRepository;
        this.escalationRepository = escalationRepository;
        this.trackingRepository = trackingRepository;
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EscalationRuleResponse> listRules() {
        return ruleRepository.findAllByOrderByEscalationLevelAsc().stream()
                .map(mapper::toRuleResponse)
                .toList();
    }

    @Override
    @Transactional
    public EscalationRuleResponse updateRule(int level, UpdateEscalationRuleRequest request, Long actorId, String ipAddress) {
        EscalationRule rule = ruleRepository.findByEscalationLevel(level)
                .orElseThrow(() -> new ResourceNotFoundException("Escalation rule not found for level " + level));
        rule.setName(request.name().trim());
        rule.setTriggerCondition(request.triggerCondition());
        rule.setDelayMinutesAfterTrigger(request.delayMinutesAfterTrigger());
        rule.setNotifyAssignedAgent(request.notifyAssignedAgent());
        rule.setNotifyAdmins(request.notifyAdmins());
        rule.setMarkCriticallyEscalated(request.markCriticallyEscalated());
        rule.setActive(request.active());

        EscalationRule saved = ruleRepository.save(rule);
        User actor = userRepository.findWithRoleById(actorId).orElse(null);
        auditService.log(actor, actor != null ? actor.getEmail() : null, AuditAction.ADMIN_ACTION,
                "EscalationRule", String.valueOf(level),
                "Updated escalation rule level " + level + " (" + saved.getTriggerCondition() + ")", ipAddress);
        return mapper.toRuleResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<EscalationResponse> listEscalations(Pageable pageable) {
        Page<EscalationResponse> page = escalationRepository.findAllByOrderByEscalatedAtDesc(pageable)
                .map(mapper::toEscalationResponse);
        return PageResponse.from(page);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EscalationResponse> listByTicket(Long ticketId) {
        if (!ticketRepository.existsById(ticketId)) {
            throw new ResourceNotFoundException("Ticket not found");
        }
        return escalationRepository.findByTicketIdOrderByEscalationLevelAsc(ticketId).stream()
                .map(mapper::toEscalationResponse)
                .toList();
    }

    @Override
    @Transactional
    public int evaluateEscalations() {
        List<EscalationRule> rules = ruleRepository.findByActiveTrueOrderByEscalationLevelAsc();
        if (rules.isEmpty()) {
            return 0;
        }

        Instant now = Instant.now();
        List<SlaTracking> activeTrackings = trackingRepository.findActiveNonPaused(TERMINAL_STATUSES);
        int triggeredCount = 0;

        for (SlaTracking tracking : activeTrackings) {
            Ticket ticket = tracking.getTicket();
            for (EscalationRule rule : rules) {
                if (escalationRepository.existsByTicketIdAndEscalationLevel(ticket.getId(), rule.getEscalationLevel())) {
                    continue;
                }
                if (isRuleTriggered(tracking, rule, now)) {
                    triggerEscalation(ticket, rule);
                    triggeredCount++;
                }
            }
        }
        return triggeredCount;
    }

    public boolean isRuleTriggered(SlaTracking tracking, EscalationRule rule, Instant now) {
        long delayMin = rule.getDelayMinutesAfterTrigger();
        return switch (rule.getTriggerCondition()) {
            case RESPONSE_BREACH -> tracking.isResponseBreached()
                    && !now.isBefore(tracking.getResponseDueAt().plus(delayMin, ChronoUnit.MINUTES));
            case RESOLUTION_WARNING -> tracking.isResolutionWarningSent()
                    && !now.isBefore(tracking.getCreatedAt().plus(delayMin, ChronoUnit.MINUTES));
            case RESOLUTION_BREACH -> tracking.isResolutionBreached()
                    && !now.isBefore(tracking.getResolutionDueAt().plus(delayMin, ChronoUnit.MINUTES));
        };
    }

    private void triggerEscalation(Ticket ticket, EscalationRule rule) {
        String reason = String.format("%s triggered (%s + %dm delay)",
                rule.getName(), rule.getTriggerCondition(), rule.getDelayMinutesAfterTrigger());

        User primaryNotified = null;
        if (rule.isNotifyAssignedAgent() && ticket.getAssignedAgent() != null) {
            primaryNotified = ticket.getAssignedAgent();
            notificationService.notifyUser(
                    primaryNotified,
                    ticket,
                    NotificationType.TICKET_ESCALATED,
                    "Escalation Level " + rule.getEscalationLevel() + ": " + ticket.getTicketNumber(),
                    reason + " for [" + ticket.getPriority() + "] " + ticket.getTitle()
            );
        }

        if (rule.isNotifyAdmins()) {
            notificationService.notifyAllAdmins(
                    ticket,
                    NotificationType.TICKET_ESCALATED,
                    "Escalation Level " + rule.getEscalationLevel() + ": " + ticket.getTicketNumber(),
                    reason + " for [" + ticket.getPriority() + "] " + ticket.getTitle()
            );
        }

        Escalation escalation = new Escalation();
        escalation.setTicket(ticket);
        escalation.setEscalationLevel(rule.getEscalationLevel());
        escalation.setEscalationReason(reason);
        escalation.setPreviousStatus(ticket.getStatus());
        escalation.setTriggeredBy("SCHEDULER");
        escalation.setNotifiedUser(primaryNotified);
        escalation.setNotificationResult((rule.isNotifyAssignedAgent() || rule.isNotifyAdmins()) ? "SENT" : "SKIPPED");
        escalationRepository.save(escalation);

        if (rule.getEscalationLevel() > ticket.getEscalationLevel()) {
            ticket.setEscalationLevel(rule.getEscalationLevel());
        }
        if (rule.isMarkCriticallyEscalated() && ticket.getPriority() != TicketPriority.CRITICAL) {
            ticket.setPriority(TicketPriority.CRITICAL);
        }
        ticketRepository.save(ticket);

        auditService.log(null, "scheduler", AuditAction.ESCALATION_TRIGGERED,
                "Ticket", ticket.getTicketNumber(),
                "Escalated to level " + rule.getEscalationLevel() + ": " + reason, null);
    }
}

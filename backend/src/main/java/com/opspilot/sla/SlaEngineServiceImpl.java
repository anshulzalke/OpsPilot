package com.opspilot.sla;

import com.opspilot.audit.AuditService;
import com.opspilot.dto.request.UpdateSlaPolicyRequest;
import com.opspilot.dto.response.SlaPolicyResponse;
import com.opspilot.dto.response.SlaSummaryResponse;
import com.opspilot.dto.response.SlaTrackingResponse;
import com.opspilot.entity.*;
import com.opspilot.entity.enums.*;
import com.opspilot.exception.BusinessException;
import com.opspilot.exception.ResourceNotFoundException;
import com.opspilot.mapper.SlaAndEscalationMapper;
import com.opspilot.notification.NotificationService;
import com.opspilot.repository.SlaPolicyRepository;
import com.opspilot.repository.SlaTrackingRepository;
import com.opspilot.repository.TicketRepository;
import com.opspilot.repository.UserRepository;
import com.opspilot.security.TicketAccessValidator;
import com.opspilot.security.UserPrincipal;
import com.opspilot.service.TicketLifecycleHook;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;

@Service
@Order(10)
public class SlaEngineServiceImpl implements SlaService, TicketLifecycleHook {

    private static final EnumSet<TicketStatus> TERMINAL_STATUSES =
            EnumSet.of(TicketStatus.RESOLVED, TicketStatus.CLOSED, TicketStatus.CANCELLED);

    private final SlaPolicyRepository policyRepository;
    private final SlaTrackingRepository trackingRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final SlaDeadlineCalculator deadlineCalculator;
    private final TicketAccessValidator accessValidator;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final SlaAndEscalationMapper mapper;

    public SlaEngineServiceImpl(
            SlaPolicyRepository policyRepository,
            SlaTrackingRepository trackingRepository,
            TicketRepository ticketRepository,
            UserRepository userRepository,
            SlaDeadlineCalculator deadlineCalculator,
            TicketAccessValidator accessValidator,
            NotificationService notificationService,
            AuditService auditService,
            SlaAndEscalationMapper mapper
    ) {
        this.policyRepository = policyRepository;
        this.trackingRepository = trackingRepository;
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.deadlineCalculator = deadlineCalculator;
        this.accessValidator = accessValidator;
        this.notificationService = notificationService;
        this.auditService = auditService;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public void onTicketCreated(Ticket ticket) {
        if (trackingRepository.findByTicketId(ticket.getId()).isPresent()) {
            return;
        }
        SlaPolicy policy = policyRepository.findByPriority(ticket.getPriority())
                .orElseThrow(() -> new ResourceNotFoundException("SLA policy missing for priority " + ticket.getPriority()));

        Instant baseTime = ticket.getCreatedAt() != null ? ticket.getCreatedAt() : Instant.now();
        SlaTracking tracking = new SlaTracking();
        tracking.setTicket(ticket);
        tracking.setSlaPolicy(policy);
        tracking.setResponseDueAt(deadlineCalculator.calculateDeadline(baseTime, policy.getResponseTargetMinutes(), policy));
        tracking.setResolutionDueAt(deadlineCalculator.calculateDeadline(baseTime, policy.getResolutionTargetMinutes(), policy));
        tracking.setSlaStatus(SlaStatus.ON_TRACK);
        trackingRepository.save(tracking);
    }

    @Override
    @Transactional
    public void onPublicReply(Ticket ticket, Comment comment) {
        if (comment.getAuthor().getRole().getName() == RoleName.AGENT
                || comment.getAuthor().getRole().getName() == RoleName.ADMIN) {
            trackingRepository.findByTicketId(ticket.getId()).ifPresent(tracking -> {
                if (tracking.getFirstResponseAt() == null) {
                    Instant responseTime = ticket.getFirstRespondedAt() != null ? ticket.getFirstRespondedAt() : Instant.now();
                    tracking.setFirstResponseAt(responseTime);
                    if (responseTime.isAfter(tracking.getResponseDueAt())) {
                        tracking.setResponseBreached(true);
                        tracking.setSlaStatus(SlaStatus.BREACHED);
                    }
                    trackingRepository.save(tracking);
                }
            });
        }
    }

    @Override
    @Transactional
    public void onTicketStatusChanged(Ticket ticket, TicketStatus fromStatus, TicketStatus toStatus) {
        trackingRepository.findByTicketId(ticket.getId()).ifPresent(tracking -> {
            Instant now = Instant.now();

            if (ticket.getFirstRespondedAt() != null && tracking.getFirstResponseAt() == null) {
                tracking.setFirstResponseAt(ticket.getFirstRespondedAt());
                if (tracking.getFirstResponseAt().isAfter(tracking.getResponseDueAt())) {
                    tracking.setResponseBreached(true);
                }
            }

            if (toStatus == TicketStatus.PENDING && tracking.getPausedAt() == null) {
                tracking.setPausedAt(now);
                tracking.setSlaStatus(SlaStatus.PAUSED);
                trackingRepository.save(tracking);
                return;
            }

            if (fromStatus == TicketStatus.PENDING && tracking.getPausedAt() != null) {
                long pausedSec = Math.max(0L, Duration.between(tracking.getPausedAt(), now).getSeconds());
                tracking.setTotalPausedSeconds(tracking.getTotalPausedSeconds() + pausedSec);
                if (tracking.getFirstResponseAt() == null) {
                    tracking.setResponseDueAt(tracking.getResponseDueAt().plusSeconds(pausedSec));
                }
                tracking.setResolutionDueAt(tracking.getResolutionDueAt().plusSeconds(pausedSec));
                tracking.setPausedAt(null);
            }

            if (toStatus == TicketStatus.RESOLVED || toStatus == TicketStatus.CLOSED) {
                Instant resolvedAt = ticket.getResolvedAt() != null ? ticket.getResolvedAt() : now;
                tracking.setResolvedAt(resolvedAt);
                if (resolvedAt.isAfter(tracking.getResolutionDueAt())) {
                    tracking.setResolutionBreached(true);
                }
                boolean anyBreach = tracking.isResponseBreached() || tracking.isResolutionBreached();
                tracking.setSlaStatus(anyBreach ? SlaStatus.BREACHED : SlaStatus.MET);
            } else if (toStatus == TicketStatus.REOPENED) {
                tracking.setResolvedAt(null);
                tracking.setSlaStatus(evaluateLiveStatus(tracking, now));
            } else if (tracking.getSlaStatus() == SlaStatus.PAUSED) {
                tracking.setSlaStatus(evaluateLiveStatus(tracking, now));
            }

            trackingRepository.save(tracking);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public List<SlaPolicyResponse> listPolicies() {
        return policyRepository.findAllByOrderByResponseTargetMinutesAsc().stream()
                .map(mapper::toPolicyResponse)
                .toList();
    }

    @Override
    @Transactional
    public SlaPolicyResponse updatePolicy(TicketPriority priority, UpdateSlaPolicyRequest request, Long actorId, String ipAddress) {
        if (request.resolutionTargetMinutes() < request.responseTargetMinutes()) {
            throw new BusinessException("Resolution target must be greater than or equal to response target", HttpStatus.BAD_REQUEST);
        }

        SlaPolicy policy = policyRepository.findByPriority(priority)
                .orElseThrow(() -> new ResourceNotFoundException("SLA policy not found for priority " + priority));
        policy.setResponseTargetMinutes(request.responseTargetMinutes());
        policy.setResolutionTargetMinutes(request.resolutionTargetMinutes());
        policy.setWarningThresholdPercent(request.warningThresholdPercent());
        policy.setBusinessHoursOnly(request.businessHoursOnly());
        policy.setActive(request.active());

        SlaPolicy saved = policyRepository.save(policy);
        User actor = userRepository.findWithRoleById(actorId).orElse(null);
        auditService.log(actor, actor != null ? actor.getEmail() : null, AuditAction.SLA_POLICY_UPDATED,
                "SlaPolicy", priority.name(),
                String.format("Updated %s SLA: response=%dm, resolution=%dm, warning=%d%%",
                        priority, saved.getResponseTargetMinutes(), saved.getResolutionTargetMinutes(), saved.getWarningThresholdPercent()),
                ipAddress);
        return mapper.toPolicyResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public SlaTrackingResponse getTicketSla(Long ticketId, UserPrincipal principal) {
        Ticket ticket = ticketRepository.findDetailById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        accessValidator.assertCanView(ticket, principal);

        SlaTracking tracking = trackingRepository.findByTicketId(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("SLA tracking not found for ticket"));
        return mapper.toTrackingResponse(tracking);
    }

    @Override
    @Transactional(readOnly = true)
    public SlaSummaryResponse getComplianceSummary() {
        long total = trackingRepository.count();
        long onTrack = trackingRepository.countBySlaStatus(SlaStatus.ON_TRACK);
        long atRisk = trackingRepository.countBySlaStatus(SlaStatus.AT_RISK);
        long breached = trackingRepository.countByResponseBreachedTrueOrResolutionBreachedTrue();
        long met = trackingRepository.countBySlaStatus(SlaStatus.MET);
        long paused = trackingRepository.countBySlaStatus(SlaStatus.PAUSED);

        double compliancePct = total == 0 ? 100.0 : Math.round(((double) (total - breached) / total) * 10000.0) / 100.0;
        return new SlaSummaryResponse(total, onTrack, atRisk, breached, met, paused, compliancePct);
    }

    @Override
    @Transactional
    public int sweepActiveSlas() {
        Instant now = Instant.now();
        List<SlaTracking> activeList = trackingRepository.findActiveNonPaused(TERMINAL_STATUSES);
        int updatedCount = 0;

        for (SlaTracking tracking : activeList) {
            boolean changed = evaluateAndNotify(tracking, now);
            if (changed) {
                trackingRepository.save(tracking);
                updatedCount++;
            }
        }
        return updatedCount;
    }

    public boolean evaluateAndNotify(SlaTracking tracking, Instant now) {
        boolean changed = false;
        Ticket ticket = tracking.getTicket();
        SlaPolicy policy = tracking.getSlaPolicy();

        // 1. Check Response SLA if not yet responded
        if (tracking.getFirstResponseAt() == null) {
            if (now.isAfter(tracking.getResponseDueAt()) && !tracking.isResponseBreached()) {
                tracking.setResponseBreached(true);
                tracking.setSlaStatus(SlaStatus.BREACHED);
                changed = true;
                notifySlaEvent(ticket, NotificationType.SLA_BREACHED,
                        "Response SLA breached: " + ticket.getTicketNumber(),
                        "First-response SLA deadline has passed for [" + ticket.getPriority() + "] " + ticket.getTitle(),
                        true);
            } else if (!tracking.isResponseBreached() && !tracking.isResponseWarningSent()
                    && isApproaching(tracking.getCreatedAt(), tracking.getResponseDueAt(), now, policy.getWarningThresholdPercent())) {
                tracking.setResponseWarningSent(true);
                if (tracking.getSlaStatus() == SlaStatus.ON_TRACK) {
                    tracking.setSlaStatus(SlaStatus.AT_RISK);
                }
                changed = true;
                notifySlaEvent(ticket, NotificationType.SLA_WARNING,
                        "Response SLA approaching: " + ticket.getTicketNumber(),
                        "Response deadline is approaching for [" + ticket.getPriority() + "] " + ticket.getTitle(),
                        false);
            }
        }

        // 2. Check Resolution SLA if not yet resolved
        if (tracking.getResolvedAt() == null) {
            if (now.isAfter(tracking.getResolutionDueAt()) && !tracking.isResolutionBreached()) {
                tracking.setResolutionBreached(true);
                tracking.setSlaStatus(SlaStatus.BREACHED);
                changed = true;
                notifySlaEvent(ticket, NotificationType.SLA_BREACHED,
                        "Resolution SLA breached: " + ticket.getTicketNumber(),
                        "Resolution SLA deadline has passed for [" + ticket.getPriority() + "] " + ticket.getTitle(),
                        true);
            } else if (!tracking.isResolutionBreached() && !tracking.isResolutionWarningSent()
                    && isApproaching(tracking.getCreatedAt(), tracking.getResolutionDueAt(), now, policy.getWarningThresholdPercent())) {
                tracking.setResolutionWarningSent(true);
                if (tracking.getSlaStatus() == SlaStatus.ON_TRACK) {
                    tracking.setSlaStatus(SlaStatus.AT_RISK);
                }
                changed = true;
                notifySlaEvent(ticket, NotificationType.SLA_WARNING,
                        "Resolution SLA approaching: " + ticket.getTicketNumber(),
                        "Resolution deadline is approaching for [" + ticket.getPriority() + "] " + ticket.getTitle(),
                        false);
            }
        }

        return changed;
    }

    private SlaStatus evaluateLiveStatus(SlaTracking tracking, Instant now) {
        if (tracking.isResponseBreached() || tracking.isResolutionBreached()
                || (tracking.getFirstResponseAt() == null && now.isAfter(tracking.getResponseDueAt()))
                || (tracking.getResolvedAt() == null && now.isAfter(tracking.getResolutionDueAt()))) {
            return SlaStatus.BREACHED;
        }
        if (tracking.isResponseWarningSent() || tracking.isResolutionWarningSent()) {
            return SlaStatus.AT_RISK;
        }
        return SlaStatus.ON_TRACK;
    }

    private boolean isApproaching(Instant start, Instant due, Instant now, int thresholdPercent) {
        Instant base = start != null ? start : due.minusSeconds(60);
        long totalMillis = Duration.between(base, due).toMillis();
        if (totalMillis <= 0) {
            return true;
        }
        long elapsedMillis = Duration.between(base, now).toMillis();
        return elapsedMillis >= (totalMillis * thresholdPercent) / 100.0;
    }

    private void notifySlaEvent(Ticket ticket, NotificationType type, String title, String message, boolean includeAdmins) {
        if (ticket.getAssignedAgent() != null) {
            notificationService.notifyUser(ticket.getAssignedAgent(), ticket, type, title, message);
        }
        if (includeAdmins || ticket.getAssignedAgent() == null) {
            notificationService.notifyAllAdmins(ticket, type, title, message);
        }
    }
}

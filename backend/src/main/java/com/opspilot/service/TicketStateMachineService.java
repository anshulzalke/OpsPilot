package com.opspilot.service;

import com.opspilot.entity.Ticket;
import com.opspilot.entity.TicketStatusHistory;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.RoleName;
import com.opspilot.entity.enums.TicketStatus;
import com.opspilot.exception.BusinessException;
import com.opspilot.repository.TicketStatusHistoryRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Service
public class TicketStateMachineService {

    private static final Map<TicketStatus, Set<TicketStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(TicketStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(TicketStatus.OPEN, EnumSet.of(
                TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(TicketStatus.ASSIGNED, EnumSet.of(
                TicketStatus.OPEN, TicketStatus.IN_PROGRESS, TicketStatus.PENDING, TicketStatus.RESOLVED, TicketStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(TicketStatus.IN_PROGRESS, EnumSet.of(
                TicketStatus.ASSIGNED, TicketStatus.PENDING, TicketStatus.RESOLVED, TicketStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(TicketStatus.PENDING, EnumSet.of(
                TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED, TicketStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(TicketStatus.RESOLVED, EnumSet.of(
                TicketStatus.CLOSED, TicketStatus.REOPENED));
        ALLOWED_TRANSITIONS.put(TicketStatus.CLOSED, EnumSet.of(
                TicketStatus.REOPENED));
        ALLOWED_TRANSITIONS.put(TicketStatus.REOPENED, EnumSet.of(
                TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED, TicketStatus.CANCELLED));
        ALLOWED_TRANSITIONS.put(TicketStatus.CANCELLED, EnumSet.noneOf(TicketStatus.class));
    }

    private final TicketStatusHistoryRepository historyRepository;

    public TicketStateMachineService(TicketStatusHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @Transactional
    public void recordInitialStatus(Ticket ticket, User actor, String reason) {
        TicketStatusHistory history = new TicketStatusHistory();
        history.setTicket(ticket);
        history.setFromStatus(null);
        history.setToStatus(ticket.getStatus());
        history.setChangedBy(actor);
        history.setReason(reason);
        historyRepository.save(history);
    }

    @Transactional
    public void transition(Ticket ticket, TicketStatus targetStatus, User actor, RoleName actorRole, String reason, String resolutionSummary) {
        TicketStatus currentStatus = ticket.getStatus();
        if (currentStatus == targetStatus) {
            throw new BusinessException("Ticket is already in status " + targetStatus, HttpStatus.BAD_REQUEST);
        }

        Set<TicketStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(currentStatus, EnumSet.noneOf(TicketStatus.class));
        if (!allowed.contains(targetStatus)) {
            throw new BusinessException(
                    "Invalid status transition from " + currentStatus + " to " + targetStatus,
                    HttpStatus.BAD_REQUEST
            );
        }

        enforceRoleTransitionPermission(ticket, currentStatus, targetStatus, actor, actorRole);

        Instant now = Instant.now();
        ticket.setStatus(targetStatus);

        if (targetStatus == TicketStatus.IN_PROGRESS && ticket.getFirstRespondedAt() == null) {
            ticket.setFirstRespondedAt(now);
        }
        if (targetStatus == TicketStatus.RESOLVED) {
            if (resolutionSummary != null && !resolutionSummary.isBlank()) {
                ticket.setResolutionSummary(resolutionSummary.trim());
            } else if (ticket.getResolutionSummary() == null || ticket.getResolutionSummary().isBlank()) {
                throw new BusinessException("Resolution summary is required when resolving a ticket", HttpStatus.BAD_REQUEST);
            }
            ticket.setResolvedAt(now);
            if (ticket.getFirstRespondedAt() == null) {
                ticket.setFirstRespondedAt(now);
            }
        }
        if (targetStatus == TicketStatus.CLOSED) {
            if (ticket.getResolvedAt() == null) {
                ticket.setResolvedAt(now);
            }
            ticket.setClosedAt(now);
        }
        if (targetStatus == TicketStatus.REOPENED) {
            ticket.setReopenedCount(ticket.getReopenedCount() + 1);
            ticket.setClosedAt(null);
            ticket.setResolvedAt(null);
        }

        TicketStatusHistory history = new TicketStatusHistory();
        history.setTicket(ticket);
        history.setFromStatus(currentStatus);
        history.setToStatus(targetStatus);
        history.setChangedBy(actor);
        history.setReason(reason != null && !reason.isBlank() ? reason.trim() : "Status updated to " + targetStatus);
        historyRepository.save(history);
    }

    private void enforceRoleTransitionPermission(
            Ticket ticket,
            TicketStatus fromStatus,
            TicketStatus toStatus,
            User actor,
            RoleName actorRole
    ) {
        if (actorRole == RoleName.ADMIN) {
            return;
        }
        if (actorRole == RoleName.EMPLOYEE) {
            boolean isOwner = ticket.getRequester().getId().equals(actor.getId());
            if (!isOwner) {
                throw new AccessDeniedException("Employees can only update their own tickets");
            }
            boolean allowedEmployeeAction =
                    (toStatus == TicketStatus.CANCELLED && EnumSet.of(TicketStatus.OPEN, TicketStatus.ASSIGNED, TicketStatus.PENDING).contains(fromStatus))
                    || (toStatus == TicketStatus.CLOSED && fromStatus == TicketStatus.RESOLVED)
                    || (toStatus == TicketStatus.REOPENED && EnumSet.of(TicketStatus.RESOLVED, TicketStatus.CLOSED).contains(fromStatus));
            if (!allowedEmployeeAction) {
                throw new AccessDeniedException("Employees cannot transition ticket to " + toStatus);
            }
            return;
        }
        if (actorRole == RoleName.AGENT) {
            boolean isAssigned = ticket.getAssignedAgent() != null && ticket.getAssignedAgent().getId().equals(actor.getId());
            if (!isAssigned) {
                throw new AccessDeniedException("Agents must claim or be assigned to the ticket before changing its status");
            }
            if (toStatus == TicketStatus.CANCELLED) {
                throw new AccessDeniedException("Only the requester or an administrator can cancel a ticket");
            }
            return;
        }
        throw new AccessDeniedException("Unsupported role");
    }
}

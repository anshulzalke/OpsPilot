package com.opspilot.security;

import com.opspilot.entity.Ticket;
import com.opspilot.entity.enums.RoleName;
import com.opspilot.entity.enums.TicketStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Set;

@Component
public class TicketAccessValidator {

    private static final Set<TicketStatus> UNASSIGNED_ELIGIBLE_STATUSES =
            EnumSet.of(TicketStatus.OPEN, TicketStatus.REOPENED);

    public void assertCanView(Ticket ticket, UserPrincipal principal) {
        RoleName role = principal.getRole();
        if (role == RoleName.ADMIN) {
            return;
        }
        if (role == RoleName.EMPLOYEE) {
            if (!ticket.getRequester().getId().equals(principal.getId())) {
                throw new AccessDeniedException("Employees can only view their own tickets");
            }
            return;
        }
        if (role == RoleName.AGENT) {
            boolean assignedToMe = ticket.getAssignedAgent() != null
                    && ticket.getAssignedAgent().getId().equals(principal.getId());
            boolean eligibleUnassigned = ticket.getAssignedAgent() == null
                    && UNASSIGNED_ELIGIBLE_STATUSES.contains(ticket.getStatus());
            if (!assignedToMe && !eligibleUnassigned) {
                throw new AccessDeniedException("Agents can only access assigned tickets or eligible unassigned tickets");
            }
            return;
        }
        throw new AccessDeniedException("Unsupported role");
    }

    public void assertCanModifyTicketFields(Ticket ticket, UserPrincipal principal) {
        RoleName role = principal.getRole();
        if (role == RoleName.ADMIN) {
            return;
        }
        if (role == RoleName.EMPLOYEE && ticket.getRequester().getId().equals(principal.getId())) {
            return;
        }
        throw new AccessDeniedException("You do not have permission to edit ticket details");
    }

    public void assertCanPostComment(Ticket ticket, UserPrincipal principal, boolean internalNote) {
        assertCanView(ticket, principal);
        if (internalNote && principal.getRole() == RoleName.EMPLOYEE) {
            throw new AccessDeniedException("Employees cannot create internal notes");
        }
        if (principal.getRole() == RoleName.AGENT && ticket.getAssignedAgent() == null) {
            throw new AccessDeniedException("Claim or assign the ticket before commenting");
        }
    }

    public boolean canSeeInternalNotes(UserPrincipal principal) {
        return principal.getRole() == RoleName.ADMIN || principal.getRole() == RoleName.AGENT;
    }
}

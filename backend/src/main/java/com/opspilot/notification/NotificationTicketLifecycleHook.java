package com.opspilot.notification;

import com.opspilot.entity.Comment;
import com.opspilot.entity.Ticket;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.AssignmentType;
import com.opspilot.entity.enums.NotificationType;
import com.opspilot.entity.enums.RoleName;
import com.opspilot.entity.enums.TicketStatus;
import com.opspilot.service.TicketLifecycleHook;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(20)
public class NotificationTicketLifecycleHook implements TicketLifecycleHook {

    private final NotificationService notificationService;

    public NotificationTicketLifecycleHook(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public void onTicketCreated(Ticket ticket) {
        notificationService.notifyUser(
                ticket.getRequester(),
                ticket,
                NotificationType.TICKET_CREATED,
                "Ticket " + ticket.getTicketNumber() + " received",
                "Your support ticket \"" + ticket.getTitle() + "\" has been logged with priority " + ticket.getPriority() + "."
        );
    }

    @Override
    public void onTicketAssigned(Ticket ticket, User agent, AssignmentType assignmentType) {
        NotificationType type = assignmentType == AssignmentType.REASSIGNMENT
                ? NotificationType.TICKET_REASSIGNED
                : NotificationType.TICKET_ASSIGNED;
        String verb = assignmentType == AssignmentType.REASSIGNMENT ? "reassigned" : "assigned";

        notificationService.notifyUser(
                agent,
                ticket,
                type,
                "Ticket " + ticket.getTicketNumber() + " " + verb + " to you",
                "[" + ticket.getPriority() + "] " + ticket.getTitle()
        );
        notificationService.notifyUser(
                ticket.getRequester(),
                ticket,
                type,
                "Agent " + verb + " to " + ticket.getTicketNumber(),
                agent.getFullName() + " is now handling your ticket."
        );
    }

    @Override
    public void onTicketUnassignedNoAgent(Ticket ticket) {
        notificationService.notifyAllAdmins(
                ticket,
                NotificationType.UNASSIGNED_ALERT,
                "Unassigned ticket alert: " + ticket.getTicketNumber(),
                "No eligible agent was available for [" + ticket.getPriority() + "] " + ticket.getTitle() + "."
        );
    }

    @Override
    public void onTicketStatusChanged(Ticket ticket, TicketStatus fromStatus, TicketStatus toStatus) {
        if (toStatus == TicketStatus.RESOLVED) {
            notificationService.notifyUser(
                    ticket.getRequester(),
                    ticket,
                    NotificationType.TICKET_RESOLVED,
                    "Ticket " + ticket.getTicketNumber() + " resolved",
                    "Your ticket has been resolved: " + ticket.getResolutionSummary()
            );
        }
    }

    @Override
    public void onPublicReply(Ticket ticket, Comment comment) {
        if (comment.getAuthor().getRole().getName() == RoleName.AGENT
                || comment.getAuthor().getRole().getName() == RoleName.ADMIN) {
            notificationService.notifyUser(
                    ticket.getRequester(),
                    ticket,
                    NotificationType.AGENT_REPLIED,
                    "New reply on " + ticket.getTicketNumber(),
                    comment.getAuthor().getFullName() + " replied: " + truncate(comment.getBody(), 140)
            );
        }
    }

    private String truncate(String text, int maxLen) {
        if (text == null || text.length() <= maxLen) return text;
        return text.substring(0, maxLen - 3) + "...";
    }
}

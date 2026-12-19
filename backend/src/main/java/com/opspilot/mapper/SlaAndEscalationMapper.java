package com.opspilot.mapper;

import com.opspilot.dto.response.*;
import com.opspilot.entity.*;
import org.springframework.stereotype.Component;

@Component
public class SlaAndEscalationMapper {

    public SlaPolicyResponse toPolicyResponse(SlaPolicy policy) {
        return new SlaPolicyResponse(
                policy.getId(),
                policy.getPriority(),
                policy.getResponseTargetMinutes(),
                policy.getResolutionTargetMinutes(),
                policy.getWarningThresholdPercent(),
                policy.isBusinessHoursOnly(),
                policy.isActive()
        );
    }

    public SlaTrackingResponse toTrackingResponse(SlaTracking tracking) {
        SlaPolicy policy = tracking.getSlaPolicy();
        Ticket ticket = tracking.getTicket();
        return new SlaTrackingResponse(
                tracking.getId(),
                ticket.getId(),
                ticket.getTicketNumber(),
                policy.getResponseTargetMinutes(),
                policy.getResolutionTargetMinutes(),
                policy.getWarningThresholdPercent(),
                tracking.getResponseDueAt(),
                tracking.getResolutionDueAt(),
                tracking.getFirstResponseAt(),
                tracking.getResolvedAt(),
                tracking.isResponseWarningSent(),
                tracking.isResolutionWarningSent(),
                tracking.isResponseBreached(),
                tracking.isResolutionBreached(),
                tracking.getSlaStatus(),
                tracking.getTotalPausedSeconds()
        );
    }

    public EscalationRuleResponse toRuleResponse(EscalationRule rule) {
        return new EscalationRuleResponse(
                rule.getId(),
                rule.getEscalationLevel(),
                rule.getName(),
                rule.getTriggerCondition(),
                rule.getDelayMinutesAfterTrigger(),
                rule.isNotifyAssignedAgent(),
                rule.isNotifyAdmins(),
                rule.isMarkCriticallyEscalated(),
                rule.isActive()
        );
    }

    public EscalationResponse toEscalationResponse(Escalation escalation) {
        return new EscalationResponse(
                escalation.getId(),
                escalation.getTicket().getId(),
                escalation.getTicket().getTicketNumber(),
                escalation.getEscalationLevel(),
                escalation.getEscalationReason(),
                escalation.getPreviousStatus(),
                escalation.getTriggeredBy(),
                escalation.getNotifiedUser() != null ? escalation.getNotifiedUser().getId() : null,
                escalation.getNotifiedUser() != null ? escalation.getNotifiedUser().getFullName() : null,
                escalation.getNotificationResult(),
                escalation.getEscalatedAt()
        );
    }

    public NotificationResponse toNotificationResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getTicket() != null ? notification.getTicket().getId() : null,
                notification.getTicket() != null ? notification.getTicket().getTicketNumber() : null,
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.isRead(),
                notification.getReadAt(),
                notification.isEmailSent(),
                notification.getCreatedAt()
        );
    }
}

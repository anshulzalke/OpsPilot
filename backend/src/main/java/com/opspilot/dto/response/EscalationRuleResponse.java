package com.opspilot.dto.response;

import com.opspilot.entity.enums.EscalationTrigger;

public record EscalationRuleResponse(
        Long id,
        int escalationLevel,
        String name,
        EscalationTrigger triggerCondition,
        int delayMinutesAfterTrigger,
        boolean notifyAssignedAgent,
        boolean notifyAdmins,
        boolean markCriticallyEscalated,
        boolean active
) {}

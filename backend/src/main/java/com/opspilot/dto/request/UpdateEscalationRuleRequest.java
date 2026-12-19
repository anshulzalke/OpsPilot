package com.opspilot.dto.request;

import com.opspilot.entity.enums.EscalationTrigger;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateEscalationRuleRequest(
        @NotBlank @Size(max = 120) String name,
        @NotNull EscalationTrigger triggerCondition,
        @Min(0) @Max(1440) int delayMinutesAfterTrigger,
        boolean notifyAssignedAgent,
        boolean notifyAdmins,
        boolean markCriticallyEscalated,
        boolean active
) {}

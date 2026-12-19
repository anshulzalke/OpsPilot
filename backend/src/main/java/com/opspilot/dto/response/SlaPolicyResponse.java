package com.opspilot.dto.response;

import com.opspilot.entity.enums.TicketPriority;

public record SlaPolicyResponse(
        Long id,
        TicketPriority priority,
        int responseTargetMinutes,
        int resolutionTargetMinutes,
        int warningThresholdPercent,
        boolean businessHoursOnly,
        boolean active
) {}

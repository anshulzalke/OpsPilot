package com.opspilot.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record UpdateSlaPolicyRequest(
        @Min(1) @Max(10080) int responseTargetMinutes,
        @Min(1) @Max(43200) int resolutionTargetMinutes,
        @Min(10) @Max(99) int warningThresholdPercent,
        boolean businessHoursOnly,
        boolean active
) {}

package com.opspilot.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record UpdateAgentSkillsRequest(
        @NotNull @Valid List<SkillEntry> skills
) {
    public record SkillEntry(
            @NotNull Long categoryId,
            @Min(1) @Max(5) int proficiencyLevel
    ) {}
}

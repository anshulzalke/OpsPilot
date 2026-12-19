package com.opspilot.dto.response;

public record AgentSkillResponse(
        Long id,
        Long agentId,
        String agentName,
        Long categoryId,
        String categoryName,
        int proficiencyLevel
) {}

package com.opspilot.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record UpdateSystemSettingsRequest(
        Map<@NotBlank String, @NotBlank @Size(max = 500) String> settings
) {}

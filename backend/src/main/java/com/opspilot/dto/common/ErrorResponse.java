package com.opspilot.dto.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        boolean success,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors,
        Instant timestamp
) {
    public static ErrorResponse of(int status, String error, String message, String path) {
        return new ErrorResponse(false, status, error, message, path, null, Instant.now());
    }

    public static ErrorResponse validation(int status, String message, String path, Map<String, String> fieldErrors) {
        return new ErrorResponse(false, status, "Validation Failed", message, path, fieldErrors, Instant.now());
    }
}

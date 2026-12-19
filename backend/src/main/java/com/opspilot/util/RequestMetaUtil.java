package com.opspilot.util;

import jakarta.servlet.http.HttpServletRequest;

public final class RequestMetaUtil {

    private RequestMetaUtil() {
    }

    public static String extractClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    public static String extractUserAgent(HttpServletRequest request) {
        String ua = request.getHeader("User-Agent");
        if (ua == null) {
            return null;
        }
        return ua.length() > 250 ? ua.substring(0, 250) : ua;
    }
}

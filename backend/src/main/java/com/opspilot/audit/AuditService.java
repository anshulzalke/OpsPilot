package com.opspilot.audit;

import com.opspilot.dto.common.PageResponse;
import com.opspilot.dto.response.AuditLogResponse;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.AuditAction;
import org.springframework.data.domain.Pageable;

public interface AuditService {

    void log(User actor, String actorEmail, AuditAction action, String entityType, String entityId, String details, String ipAddress);

    void logInNewTransaction(String actorEmail, AuditAction action, String entityType, String entityId, String details, String ipAddress);

    PageResponse<AuditLogResponse> searchLogs(AuditAction action, String entityType, String search, Pageable pageable);
}

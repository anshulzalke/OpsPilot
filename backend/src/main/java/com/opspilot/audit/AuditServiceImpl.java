package com.opspilot.audit;

import com.opspilot.dto.common.PageResponse;
import com.opspilot.dto.response.AuditLogResponse;
import com.opspilot.entity.AuditLog;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.AuditAction;
import com.opspilot.mapper.AuditLogMapper;
import com.opspilot.repository.AuditLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository auditLogRepository;
    private final AuditLogMapper auditLogMapper;

    public AuditServiceImpl(AuditLogRepository auditLogRepository, AuditLogMapper auditLogMapper) {
        this.auditLogRepository = auditLogRepository;
        this.auditLogMapper = auditLogMapper;
    }

    @Override
    @Transactional
    public void log(User actor, String actorEmail, AuditAction action, String entityType, String entityId, String details, String ipAddress) {
        saveLog(actor, actorEmail, action, entityType, entityId, details, ipAddress);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void logInNewTransaction(String actorEmail, AuditAction action, String entityType, String entityId, String details, String ipAddress) {
        saveLog(null, actorEmail, action, entityType, entityId, details, ipAddress);
    }

    private void saveLog(User actor, String actorEmail, AuditAction action, String entityType, String entityId, String details, String ipAddress) {
        AuditLog entry = new AuditLog();
        entry.setActor(actor);
        entry.setActorEmail(actorEmail != null ? actorEmail : (actor != null ? actor.getEmail() : null));
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetails(details);
        entry.setIpAddress(ipAddress);
        auditLogRepository.save(entry);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> searchLogs(AuditAction action, String entityType, String search, Pageable pageable) {
        String cleanType = (entityType == null || entityType.isBlank()) ? null : entityType.trim();
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<AuditLogResponse> page = auditLogRepository.searchLogs(action, cleanType, cleanSearch, pageable)
                .map(auditLogMapper::toResponse);
        return PageResponse.from(page);
    }
}

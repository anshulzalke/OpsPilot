package com.opspilot.service.impl;

import com.opspilot.audit.AuditService;
import com.opspilot.dto.request.UpdateSystemSettingsRequest;
import com.opspilot.dto.response.SystemSettingResponse;
import com.opspilot.entity.SystemSetting;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.AuditAction;
import com.opspilot.repository.SystemSettingRepository;
import com.opspilot.repository.UserRepository;
import com.opspilot.service.SystemSettingService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class SystemSettingServiceImpl implements SystemSettingService {

    private final SystemSettingRepository settingRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public SystemSettingServiceImpl(
            SystemSettingRepository settingRepository,
            UserRepository userRepository,
            AuditService auditService
    ) {
        this.settingRepository = settingRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SystemSettingResponse> listAll() {
        return settingRepository.findAll(Sort.by("settingKey").ascending()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public List<SystemSettingResponse> updateSettings(UpdateSystemSettingsRequest request, Long actorId, String ipAddress) {
        if (request.settings() != null && !request.settings().isEmpty()) {
            Instant now = Instant.now();
            for (Map.Entry<String, String> entry : request.settings().entrySet()) {
                settingRepository.findById(entry.getKey()).ifPresent(setting -> {
                    setting.setSettingValue(entry.getValue().trim());
                    setting.setUpdatedAt(now);
                    settingRepository.save(setting);
                });
            }
            User actor = userRepository.findWithRoleById(actorId).orElse(null);
            auditService.log(actor, actor != null ? actor.getEmail() : null, AuditAction.ADMIN_ACTION,
                    "SystemSetting", null,
                    "Updated system settings: " + String.join(", ", request.settings().keySet()),
                    ipAddress);
        }
        return listAll();
    }

    private SystemSettingResponse toResponse(SystemSetting setting) {
        return new SystemSettingResponse(
                setting.getSettingKey(),
                setting.getSettingValue(),
                setting.getDescription(),
                setting.getUpdatedAt()
        );
    }
}

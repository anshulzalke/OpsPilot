package com.opspilot.service;

import com.opspilot.dto.request.UpdateSystemSettingsRequest;
import com.opspilot.dto.response.SystemSettingResponse;

import java.util.List;

public interface SystemSettingService {

    List<SystemSettingResponse> listAll();

    List<SystemSettingResponse> updateSettings(UpdateSystemSettingsRequest request, Long actorId, String ipAddress);
}

package com.opspilot.service;

import com.opspilot.dto.request.ChangePasswordRequest;
import com.opspilot.dto.request.UpdateProfileRequest;
import com.opspilot.dto.response.UserResponse;

public interface UserService {

    UserResponse getProfile(Long userId);

    UserResponse updateProfile(Long userId, UpdateProfileRequest request);

    void changePassword(Long userId, ChangePasswordRequest request, String ipAddress);

    UserResponse updateAgentAvailability(Long userId, boolean available);
}

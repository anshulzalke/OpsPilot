package com.opspilot.service;

import com.opspilot.dto.request.LoginRequest;
import com.opspilot.dto.request.RegisterRequest;
import com.opspilot.dto.response.AuthResponse;
import com.opspilot.dto.response.UserResponse;
import org.springframework.http.ResponseCookie;

public interface AuthService {

    record AuthSessionResult(AuthResponse response, ResponseCookie refreshCookie) {}

    AuthSessionResult register(RegisterRequest request, String ipAddress, String userAgent);

    AuthSessionResult login(LoginRequest request, String ipAddress, String userAgent);

    AuthSessionResult refresh(String rawRefreshToken, String ipAddress, String userAgent);

    ResponseCookie logout(String rawRefreshToken, Long currentUserId, String ipAddress);

    UserResponse getCurrentUser(Long userId);
}

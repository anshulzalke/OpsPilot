package com.opspilot.controller;

import com.opspilot.dto.common.ApiResponse;
import com.opspilot.dto.request.ChangePasswordRequest;
import com.opspilot.dto.request.UpdateAgentAvailabilityRequest;
import com.opspilot.dto.request.UpdateProfileRequest;
import com.opspilot.dto.response.UserResponse;
import com.opspilot.security.UserPrincipal;
import com.opspilot.service.UserService;
import com.opspilot.util.RequestMetaUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(userService.getProfile(principal.getId())));
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> updateProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", userService.updateProfile(principal.getId(), request)));
    }

    @PutMapping("/me/password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest httpRequest
    ) {
        userService.changePassword(principal.getId(), request, RequestMetaUtil.extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Password updated successfully", null));
    }

    @PatchMapping("/me/availability")
    @PreAuthorize("hasRole('AGENT')")
    public ResponseEntity<ApiResponse<UserResponse>> updateAvailability(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody UpdateAgentAvailabilityRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Availability updated",
                userService.updateAgentAvailability(principal.getId(), request.available())));
    }
}

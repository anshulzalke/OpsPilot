package com.opspilot.controller;

import com.opspilot.audit.AuditService;
import com.opspilot.dto.common.ApiResponse;
import com.opspilot.dto.common.PageResponse;
import com.opspilot.dto.request.AdminCreateUserRequest;
import com.opspilot.dto.request.AdminUpdateUserRequest;
import com.opspilot.dto.request.UpdateSystemSettingsRequest;
import com.opspilot.dto.request.UpdateUserRoleRequest;
import com.opspilot.dto.request.UpdateUserStatusRequest;
import com.opspilot.dto.response.AuditLogResponse;
import com.opspilot.dto.response.SystemSettingResponse;
import com.opspilot.dto.response.UserResponse;
import com.opspilot.entity.enums.AuditAction;
import com.opspilot.entity.enums.RoleName;
import com.opspilot.security.UserPrincipal;
import com.opspilot.service.AdminUserService;
import com.opspilot.service.SystemSettingService;
import com.opspilot.util.RequestMetaUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminUserService adminUserService;
    private final SystemSettingService systemSettingService;
    private final AuditService auditService;

    public AdminController(
            AdminUserService adminUserService,
            SystemSettingService systemSettingService,
            AuditService auditService
    ) {
        this.adminUserService = adminUserService;
        this.systemSettingService = systemSettingService;
        this.auditService = auditService;
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<PageResponse<UserResponse>>> listUsers(
            @RequestParam(required = false) RoleName role,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        Sort sort = "asc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, Math.min(size, 50), sort);
        return ResponseEntity.ok(ApiResponse.ok(adminUserService.searchUsers(role, active, search, pageable)));
    }

    @GetMapping("/agents")
    public ResponseEntity<ApiResponse<List<UserResponse>>> listActiveAgents() {
        return ResponseEntity.ok(ApiResponse.ok(adminUserService.listActiveAgents()));
    }

    @PostMapping("/users")
    public ResponseEntity<ApiResponse<UserResponse>> createUser(
            @Valid @RequestBody AdminCreateUserRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        UserResponse created = adminUserService.createUser(
                request,
                principal.getId(),
                RequestMetaUtil.extractClientIp(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("User created successfully", created));
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<ApiResponse<UserResponse>> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody AdminUpdateUserRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        UserResponse updated = adminUserService.updateUser(
                id,
                request,
                principal.getId(),
                RequestMetaUtil.extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("User updated successfully", updated));
    }

    @PatchMapping("/users/{id}/role")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserRole(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRoleRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        UserResponse updated = adminUserService.updateUserRole(
                id,
                request.role(),
                principal.getId(),
                RequestMetaUtil.extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("User role updated", updated));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<ApiResponse<UserResponse>> updateUserStatus(
            @PathVariable Long id,
            @RequestBody UpdateUserStatusRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        UserResponse updated = adminUserService.updateUserStatus(
                id,
                request.active(),
                principal.getId(),
                RequestMetaUtil.extractClientIp(httpRequest)
        );
        return ResponseEntity.ok(ApiResponse.ok("User status updated", updated));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<ApiResponse<PageResponse<AuditLogResponse>>> listAuditLogs(
            @RequestParam(required = false) AuditAction action,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size
    ) {
        Pageable pageable = PageRequest.of(page, Math.min(size, 50), Sort.by("createdAt").descending());
        return ResponseEntity.ok(ApiResponse.ok(auditService.searchLogs(action, entityType, search, pageable)));
    }

    @GetMapping("/settings")
    public ResponseEntity<ApiResponse<List<SystemSettingResponse>>> listSettings() {
        return ResponseEntity.ok(ApiResponse.ok(systemSettingService.listAll()));
    }

    @PutMapping("/settings")
    public ResponseEntity<ApiResponse<List<SystemSettingResponse>>> updateSettings(
            @Valid @RequestBody UpdateSystemSettingsRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Settings updated successfully",
                systemSettingService.updateSettings(request, principal.getId(),
                        RequestMetaUtil.extractClientIp(httpRequest))));
    }
}

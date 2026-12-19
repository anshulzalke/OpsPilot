package com.opspilot.service;

import com.opspilot.dto.common.PageResponse;
import com.opspilot.dto.request.AdminCreateUserRequest;
import com.opspilot.dto.request.AdminUpdateUserRequest;
import com.opspilot.dto.response.UserResponse;
import com.opspilot.entity.enums.RoleName;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface AdminUserService {

    PageResponse<UserResponse> searchUsers(RoleName role, Boolean active, String search, Pageable pageable);

    List<UserResponse> listActiveAgents();

    UserResponse createUser(AdminCreateUserRequest request, Long actorId, String ipAddress);

    UserResponse updateUser(Long targetUserId, AdminUpdateUserRequest request, Long actorId, String ipAddress);

    UserResponse updateUserRole(Long targetUserId, RoleName newRole, Long actorId, String ipAddress);

    UserResponse updateUserStatus(Long targetUserId, boolean active, Long actorId, String ipAddress);
}

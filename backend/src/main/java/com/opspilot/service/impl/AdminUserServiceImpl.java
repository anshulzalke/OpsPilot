package com.opspilot.service.impl;

import com.opspilot.audit.AuditService;
import com.opspilot.dto.common.PageResponse;
import com.opspilot.dto.request.AdminCreateUserRequest;
import com.opspilot.dto.request.AdminUpdateUserRequest;
import com.opspilot.dto.response.UserResponse;
import com.opspilot.entity.Role;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.AuditAction;
import com.opspilot.entity.enums.RoleName;
import com.opspilot.exception.BusinessException;
import com.opspilot.exception.ResourceNotFoundException;
import com.opspilot.mapper.UserMapper;
import com.opspilot.repository.RefreshTokenRepository;
import com.opspilot.repository.RoleRepository;
import com.opspilot.repository.UserRepository;
import com.opspilot.service.AdminUserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class AdminUserServiceImpl implements AdminUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final AuditService auditService;

    public AdminUserServiceImpl(
            UserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            UserMapper userMapper,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> searchUsers(RoleName role, Boolean active, String search, Pageable pageable) {
        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<UserResponse> page = userRepository.searchUsers(role, active, cleanSearch, pageable)
                .map(userMapper::toResponse);
        return PageResponse.from(page);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> listActiveAgents() {
        return userRepository.findByRoleNameAndActiveTrue(RoleName.AGENT)
                .stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public UserResponse createUser(AdminCreateUserRequest request, Long actorId, String ipAddress) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessException("A user with this email already exists", HttpStatus.CONFLICT);
        }

        Role role = roleRepository.findByName(request.role())
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + request.role()));

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setDepartment(trimOrNull(request.department()));
        user.setJobTitle(trimOrNull(request.jobTitle()));
        user.setPhone(trimOrNull(request.phone()));
        user.setActive(true);
        user.setAgentAvailable(request.role() == RoleName.AGENT && Boolean.TRUE.equals(request.agentAvailable()));
        user.setMaxActiveTickets(request.maxActiveTickets() != null ? request.maxActiveTickets() : 10);

        User saved = userRepository.save(user);
        User actor = userRepository.findWithRoleById(actorId).orElse(null);
        auditService.log(actor, actor != null ? actor.getEmail() : null, AuditAction.USER_CREATED,
                "User", String.valueOf(saved.getId()),
                "Created user " + saved.getEmail() + " with role " + role.getName(), ipAddress);

        return userMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public UserResponse updateUser(Long targetUserId, AdminUpdateUserRequest request, Long actorId, String ipAddress) {
        User target = userRepository.findWithRoleById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        target.setFullName(request.fullName().trim());
        target.setDepartment(trimOrNull(request.department()));
        target.setJobTitle(trimOrNull(request.jobTitle()));
        target.setPhone(trimOrNull(request.phone()));
        if (request.agentAvailable() != null && target.getRole().getName() == RoleName.AGENT) {
            target.setAgentAvailable(request.agentAvailable());
        }
        if (request.maxActiveTickets() != null) {
            target.setMaxActiveTickets(request.maxActiveTickets());
        }

        User saved = userRepository.save(target);
        User actor = userRepository.findWithRoleById(actorId).orElse(null);
        auditService.log(actor, actor != null ? actor.getEmail() : null, AuditAction.USER_UPDATED,
                "User", String.valueOf(saved.getId()),
                "Updated user profile/settings for " + saved.getEmail(), ipAddress);

        return userMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public UserResponse updateUserRole(Long targetUserId, RoleName newRole, Long actorId, String ipAddress) {
        if (targetUserId.equals(actorId)) {
            throw new BusinessException("Administrators cannot change their own role", HttpStatus.BAD_REQUEST);
        }

        User target = userRepository.findWithRoleById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        RoleName previousRole = target.getRole().getName();
        if (previousRole == newRole) {
            return userMapper.toResponse(target);
        }

        Role role = roleRepository.findByName(newRole)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + newRole));
        target.setRole(role);
        if (newRole != RoleName.AGENT) {
            target.setAgentAvailable(false);
        }

        User saved = userRepository.save(target);
        refreshTokenRepository.revokeAllForUser(targetUserId, Instant.now());

        User actor = userRepository.findWithRoleById(actorId).orElse(null);
        auditService.log(actor, actor != null ? actor.getEmail() : null, AuditAction.USER_ROLE_CHANGED,
                "User", String.valueOf(saved.getId()),
                "Changed role for " + saved.getEmail() + " from " + previousRole + " to " + newRole, ipAddress);

        return userMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public UserResponse updateUserStatus(Long targetUserId, boolean active, Long actorId, String ipAddress) {
        if (targetUserId.equals(actorId) && !active) {
            throw new BusinessException("Administrators cannot deactivate their own account", HttpStatus.BAD_REQUEST);
        }

        User target = userRepository.findWithRoleById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        target.setActive(active);
        if (!active) {
            target.setAgentAvailable(false);
            refreshTokenRepository.revokeAllForUser(targetUserId, Instant.now());
        }

        User saved = userRepository.save(target);
        User actor = userRepository.findWithRoleById(actorId).orElse(null);
        auditService.log(actor, actor != null ? actor.getEmail() : null, AuditAction.USER_STATUS_CHANGED,
                "User", String.valueOf(saved.getId()),
                (active ? "Activated" : "Deactivated") + " user " + saved.getEmail(), ipAddress);

        return userMapper.toResponse(saved);
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}

package com.opspilot.service.impl;

import com.opspilot.audit.AuditService;
import com.opspilot.dto.request.ChangePasswordRequest;
import com.opspilot.dto.request.UpdateProfileRequest;
import com.opspilot.dto.response.UserResponse;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.AuditAction;
import com.opspilot.entity.enums.RoleName;
import com.opspilot.exception.BusinessException;
import com.opspilot.exception.ResourceNotFoundException;
import com.opspilot.mapper.UserMapper;
import com.opspilot.repository.RefreshTokenRepository;
import com.opspilot.repository.UserRepository;
import com.opspilot.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final AuditService auditService;

    public UserServiceImpl(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            UserMapper userMapper,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        User user = userRepository.findWithRoleById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return userMapper.toResponse(user);
    }

    @Override
    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findWithRoleById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        user.setFullName(request.fullName().trim());
        user.setDepartment(trimOrNull(request.department()));
        user.setJobTitle(trimOrNull(request.jobTitle()));
        user.setPhone(trimOrNull(request.phone()));

        return userMapper.toResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request, String ipAddress) {
        User user = userRepository.findWithRoleById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Current password is incorrect", HttpStatus.BAD_REQUEST);
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BusinessException("New password must differ from current password", HttpStatus.BAD_REQUEST);
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.revokeAllForUser(userId, Instant.now());

        auditService.log(user, user.getEmail(), AuditAction.PASSWORD_CHANGED, "User", String.valueOf(userId),
                "User changed password", ipAddress);
    }

    @Override
    @Transactional
    public UserResponse updateAgentAvailability(Long userId, boolean available) {
        User user = userRepository.findWithRoleById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.getRole().getName() != RoleName.AGENT) {
            throw new BusinessException("Only support agents can update availability status", HttpStatus.FORBIDDEN);
        }

        user.setAgentAvailable(available);
        return userMapper.toResponse(userRepository.save(user));
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}

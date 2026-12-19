package com.opspilot.service.impl;

import com.opspilot.audit.AuditService;
import com.opspilot.dto.request.LoginRequest;
import com.opspilot.dto.request.RegisterRequest;
import com.opspilot.dto.response.AuthResponse;
import com.opspilot.dto.response.UserResponse;
import com.opspilot.entity.RefreshToken;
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
import com.opspilot.security.JwtService;
import com.opspilot.security.RefreshCookieHelper;
import com.opspilot.security.TokenRevocationService;
import com.opspilot.service.AuthService;
import com.opspilot.util.HashUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshCookieHelper refreshCookieHelper;
    private final TokenRevocationService tokenRevocationService;
    private final UserMapper userMapper;
    private final AuditService auditService;
    private final long refreshExpirationMs;
    private final long rememberMeRefreshExpirationMs;

    public AuthServiceImpl(
            UserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            RefreshCookieHelper refreshCookieHelper,
            TokenRevocationService tokenRevocationService,
            UserMapper userMapper,
            AuditService auditService,
            @Value("${opspilot.jwt.refresh-expiration-ms}") long refreshExpirationMs,
            @Value("${opspilot.jwt.remember-me-refresh-expiration-ms}") long rememberMeRefreshExpirationMs
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshCookieHelper = refreshCookieHelper;
        this.tokenRevocationService = tokenRevocationService;
        this.userMapper = userMapper;
        this.auditService = auditService;
        this.refreshExpirationMs = refreshExpirationMs;
        this.rememberMeRefreshExpirationMs = rememberMeRefreshExpirationMs;
    }

    @Override
    @Transactional
    public AuthSessionResult register(RegisterRequest request, String ipAddress, String userAgent) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessException("An account with this email already exists", HttpStatus.CONFLICT);
        }

        Role employeeRole = roleRepository.findByName(RoleName.EMPLOYEE)
                .orElseThrow(() -> new IllegalStateException("EMPLOYEE role missing from database"));

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(employeeRole);
        user.setDepartment(trimOrNull(request.department()));
        user.setJobTitle(trimOrNull(request.jobTitle()));
        user.setPhone(trimOrNull(request.phone()));
        user.setActive(true);
        user.setAgentAvailable(false);
        user.setLastLoginAt(Instant.now());

        User saved = userRepository.save(user);
        auditService.log(saved, saved.getEmail(), AuditAction.USER_REGISTERED, "User", String.valueOf(saved.getId()),
                "Employee self-registered", ipAddress);

        return issueSession(saved, UUID.randomUUID().toString(), refreshExpirationMs, ipAddress, userAgent);
    }

    @Override
    @Transactional
    public AuthSessionResult login(LoginRequest request, String ipAddress, String userAgent) {
        String normalizedEmail = request.email().trim().toLowerCase();
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
            );
        } catch (AuthenticationException ex) {
            auditService.logInNewTransaction(normalizedEmail, AuditAction.LOGIN_FAILURE, "Auth", null,
                    "Authentication failed: " + ex.getClass().getSimpleName(), ipAddress);
            throw ex;
        }

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        auditService.log(user, user.getEmail(), AuditAction.LOGIN_SUCCESS, "Auth", String.valueOf(user.getId()),
                "User logged in (role=" + user.getRole().getName() + ")", ipAddress);

        long ttlMs = request.rememberMe() ? rememberMeRefreshExpirationMs : refreshExpirationMs;
        return issueSession(user, UUID.randomUUID().toString(), ttlMs, ipAddress, userAgent);
    }

    @Override
    @Transactional
    public AuthSessionResult refresh(String rawRefreshToken, String ipAddress, String userAgent) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new BusinessException("Refresh token missing", HttpStatus.UNAUTHORIZED);
        }

        String tokenHash = HashUtil.sha256Hex(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new BusinessException("Invalid refresh token", HttpStatus.UNAUTHORIZED));

        Instant now = Instant.now();
        if (existing.isRevoked()) {
            // Token reuse detected: revoke the whole token family in an independent transaction
            tokenRevocationService.revokeFamilyNow(existing.getTokenFamily());
            throw new BusinessException("Refresh token has already been rotated or revoked", HttpStatus.UNAUTHORIZED);
        }
        if (existing.isExpired()) {
            existing.setRevoked(true);
            existing.setRevokedAt(now);
            refreshTokenRepository.save(existing);
            throw new BusinessException("Refresh token has expired", HttpStatus.UNAUTHORIZED);
        }

        User user = existing.getUser();
        if (!user.isActive()) {
            tokenRevocationService.revokeAllForUserNow(user.getId());
            throw new BusinessException("User account is deactivated", HttpStatus.FORBIDDEN);
        }

        String nextRawToken = HashUtil.generateSecureToken(48);
        String nextHash = HashUtil.sha256Hex(nextRawToken);

        existing.setRevoked(true);
        existing.setRevokedAt(now);
        existing.setReplacedByHash(nextHash);
        refreshTokenRepository.save(existing);

        long remainingOrDefaultMs = Math.max(refreshExpirationMs,
                Duration.between(now, existing.getExpiresAt()).toMillis());

        RefreshToken nextEntity = new RefreshToken();
        nextEntity.setUser(user);
        nextEntity.setTokenHash(nextHash);
        nextEntity.setTokenFamily(existing.getTokenFamily());
        nextEntity.setExpiresAt(now.plusMillis(remainingOrDefaultMs));
        nextEntity.setUserAgent(userAgent);
        nextEntity.setIpAddress(ipAddress);
        refreshTokenRepository.save(nextEntity);

        String accessToken = jwtService.generateAccessToken(user);
        AuthResponse body = AuthResponse.of(accessToken, jwtService.getAccessExpirationSeconds(), userMapper.toResponse(user));
        ResponseCookie cookie = refreshCookieHelper.createCookie(nextRawToken, Duration.ofMillis(remainingOrDefaultMs));
        return new AuthSessionResult(body, cookie);
    }

    @Override
    @Transactional
    public ResponseCookie logout(String rawRefreshToken, Long currentUserId, String ipAddress) {
        Instant now = Instant.now();
        User actor = null;
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            String tokenHash = HashUtil.sha256Hex(rawRefreshToken);
            RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash).orElse(null);
            if (existing != null) {
                actor = existing.getUser();
                refreshTokenRepository.revokeFamily(existing.getTokenFamily(), now);
            }
        } else if (currentUserId != null) {
            actor = userRepository.findWithRoleById(currentUserId).orElse(null);
            refreshTokenRepository.revokeAllForUser(currentUserId, now);
        }

        if (actor != null) {
            auditService.log(actor, actor.getEmail(), AuditAction.LOGOUT, "Auth", String.valueOf(actor.getId()),
                    "User logged out", ipAddress);
        }
        return refreshCookieHelper.clearCookie();
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(Long userId) {
        User user = userRepository.findWithRoleById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return userMapper.toResponse(user);
    }

    private AuthSessionResult issueSession(User user, String tokenFamily, long ttlMs, String ipAddress, String userAgent) {
        String rawRefreshToken = HashUtil.generateSecureToken(48);
        RefreshToken refreshEntity = new RefreshToken();
        refreshEntity.setUser(user);
        refreshEntity.setTokenHash(HashUtil.sha256Hex(rawRefreshToken));
        refreshEntity.setTokenFamily(tokenFamily);
        refreshEntity.setExpiresAt(Instant.now().plusMillis(ttlMs));
        refreshEntity.setUserAgent(userAgent);
        refreshEntity.setIpAddress(ipAddress);
        refreshTokenRepository.save(refreshEntity);

        String accessToken = jwtService.generateAccessToken(user);
        AuthResponse body = AuthResponse.of(accessToken, jwtService.getAccessExpirationSeconds(), userMapper.toResponse(user));
        ResponseCookie cookie = refreshCookieHelper.createCookie(rawRefreshToken, Duration.ofMillis(ttlMs));
        return new AuthSessionResult(body, cookie);
    }

    private String trimOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}

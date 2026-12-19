package com.opspilot.controller;

import com.opspilot.dto.common.ApiResponse;
import com.opspilot.dto.request.LoginRequest;
import com.opspilot.dto.request.RegisterRequest;
import com.opspilot.dto.response.AuthResponse;
import com.opspilot.dto.response.UserResponse;
import com.opspilot.security.RefreshCookieHelper;
import com.opspilot.security.UserPrincipal;
import com.opspilot.service.AuthService;
import com.opspilot.util.RequestMetaUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final RefreshCookieHelper refreshCookieHelper;

    public AuthController(AuthService authService, RefreshCookieHelper refreshCookieHelper) {
        this.authService = authService;
        this.refreshCookieHelper = refreshCookieHelper;
    }

    @GetMapping("/csrf")
    public ResponseEntity<ApiResponse<Map<String, String>>> csrf(CsrfToken csrfToken) {
        return ResponseEntity.ok(ApiResponse.ok(Map.of("token", csrfToken.getToken())));
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request,
            CsrfToken csrfToken,
            HttpServletRequest httpRequest
    ) {
        csrfToken.getToken();
        AuthService.AuthSessionResult result = authService.register(
                request,
                RequestMetaUtil.extractClientIp(httpRequest),
                RequestMetaUtil.extractUserAgent(httpRequest)
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, result.refreshCookie().toString())
                .body(ApiResponse.ok("Account registered successfully", result.response()));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request,
            CsrfToken csrfToken,
            HttpServletRequest httpRequest
    ) {
        csrfToken.getToken();
        AuthService.AuthSessionResult result = authService.login(
                request,
                RequestMetaUtil.extractClientIp(httpRequest),
                RequestMetaUtil.extractUserAgent(httpRequest)
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, result.refreshCookie().toString())
                .body(ApiResponse.ok("Authenticated successfully", result.response()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(HttpServletRequest httpRequest) {
        String rawRefreshToken = refreshCookieHelper.extractToken(httpRequest).orElse(null);
        AuthService.AuthSessionResult result = authService.refresh(
                rawRefreshToken,
                RequestMetaUtil.extractClientIp(httpRequest),
                RequestMetaUtil.extractUserAgent(httpRequest)
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, result.refreshCookie().toString())
                .body(ApiResponse.ok("Session refreshed", result.response()));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        String rawRefreshToken = refreshCookieHelper.extractToken(httpRequest).orElse(null);
        Long userId = principal != null ? principal.getId() : null;
        ResponseCookie clearedCookie = authService.logout(
                rawRefreshToken,
                userId,
                RequestMetaUtil.extractClientIp(httpRequest)
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, clearedCookie.toString())
                .body(ApiResponse.ok("Logged out successfully", null));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(authService.getCurrentUser(principal.getId())));
    }
}

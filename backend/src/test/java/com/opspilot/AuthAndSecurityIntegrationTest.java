package com.opspilot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opspilot.dto.request.AdminCreateUserRequest;
import com.opspilot.dto.request.LoginRequest;
import com.opspilot.dto.request.RegisterRequest;
import com.opspilot.dto.request.UpdateAgentAvailabilityRequest;
import com.opspilot.entity.enums.RoleName;
import com.opspilot.security.RefreshCookieHelper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthAndSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void employeeCanRegisterLoginRefreshWithCsrfAndEnforcesRoleBoundaries() throws Exception {
        String email = "emp." + System.nanoTime() + "@opspilot.local";
        RegisterRequest registerRequest = new RegisterRequest(
                "Test Employee", email, "Password@123", "Engineering", "Developer", "9999999999"
        );

        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.user.role").value("EMPLOYEE"))
                .andExpect(cookie().exists(RefreshCookieHelper.REFRESH_COOKIE_NAME))
                .andExpect(cookie().httpOnly(RefreshCookieHelper.REFRESH_COOKIE_NAME, true))
                .andExpect(cookie().exists("XSRF-TOKEN"))
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String accessToken = regJson.path("data").path("accessToken").asText();
        Cookie refreshCookie = regResult.getResponse().getCookie(RefreshCookieHelper.REFRESH_COOKIE_NAME);
        Cookie xsrfCookie = regResult.getResponse().getCookie("XSRF-TOKEN");
        assertNotNull(refreshCookie);
        assertNotNull(xsrfCookie);

        // /me succeeds with Bearer token
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(email));

        // Employee cannot access admin endpoints or agent availability
        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/users/me/availability")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateAgentAvailabilityRequest(true))))
                .andExpect(status().isForbidden());

        // Refresh without CSRF token must be rejected
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(refreshCookie))
                .andExpect(status().isForbidden());

        // Refresh with CSRF header + cookie rotates token
        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(refreshCookie, xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfCookie.getValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andReturn();

        Cookie rotatedCookie = refreshResult.getResponse().getCookie(RefreshCookieHelper.REFRESH_COOKIE_NAME);
        assertNotNull(rotatedCookie);
        assertNotEquals(refreshCookie.getValue(), rotatedCookie.getValue());

        // Replaying already-rotated token triggers family revocation and 401
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(refreshCookie, xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfCookie.getValue()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(rotatedCookie, xsrfCookie)
                        .header("X-XSRF-TOKEN", xsrfCookie.getValue()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void seededAdminCanCreateAgentAndAuditLoginFailure() throws Exception {
        // Invalid login returns 401
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("admin@opspilot.local", "WrongPass!", false))))
                .andExpect(status().isUnauthorized());

        // Valid admin login
        MvcResult adminLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("admin@opspilot.local", "Admin@1234", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.role").value("ADMIN"))
                .andReturn();

        String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();

        String newAgentEmail = "new.agent." + System.nanoTime() + "@opspilot.local";
        AdminCreateUserRequest createAgent = new AdminCreateUserRequest(
                "New Agent", newAgentEmail, "Agent@12345", RoleName.AGENT,
                "Support", "Support Engineer", null, true, 8
        );

        mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createAgent)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.role").value("AGENT"))
                .andExpect(jsonPath("$.data.agentAvailable").value(true));

        mockMvc.perform(get("/api/v1/admin/audit-logs")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("action", "LOGIN_FAILURE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", not(empty())));
    }
}

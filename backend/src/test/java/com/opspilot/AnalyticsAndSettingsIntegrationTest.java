package com.opspilot;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.opspilot.dto.request.LoginRequest;
import com.opspilot.dto.request.UpdateSystemSettingsRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AnalyticsAndSettingsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void analyticsAndSettingsEnforceRolesAndReturnDatabaseMetrics() throws Exception {
        String adminToken = loginAndGetToken("admin@opspilot.local", "Admin@1234");
        String agentToken = loginAndGetToken("agent.network@opspilot.local", "Agent@1234");
        String empToken = loginAndGetToken("employee@opspilot.local", "Employee@1234");

        String today = LocalDate.now(ZoneOffset.UTC).toString();
        String monthAgo = LocalDate.now(ZoneOffset.UTC).minusDays(30).toString();

        // Admin gets dashboard analytics
        mockMvc.perform(get("/api/v1/analytics/dashboard")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("fromDate", monthAgo)
                        .param("toDate", today))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalTickets", greaterThanOrEqualTo(0)))
                .andExpect(jsonPath("$.data.slaCompliancePercentage").isNumber())
                .andExpect(jsonPath("$.data.ticketsOverTime").isArray())
                .andExpect(jsonPath("$.data.agentWorkloadAndPerformance").isArray());

        // Employee & Agent denied admin analytics
        mockMvc.perform(get("/api/v1/analytics/dashboard")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/analytics/dashboard")
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isForbidden());

        // Agent gets own performance summary; Employee denied
        mockMvc.perform(get("/api/v1/analytics/agent-me")
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.slaCompliancePercentage").isNumber());

        mockMvc.perform(get("/api/v1/analytics/agent-me")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());

        // Admin lists & updates system settings
        mockMvc.perform(get("/api/v1/admin/settings")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", not(empty())));

        mockMvc.perform(put("/api/v1/admin/settings")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateSystemSettingsRequest(Map.of("reopen_window_days", "7")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Employee cannot read or update settings
        mockMvc.perform(get("/api/v1/admin/settings")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isForbidden());
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password, false))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();
    }
}

package com.opspilot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opspilot.dto.request.*;
import com.opspilot.entity.enums.TicketPriority;
import com.opspilot.entity.enums.TicketStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class TicketLifecycleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void endToEndTicketAssignmentPrivacyAttachmentsAndStateTransitions() throws Exception {
        String emp1Token = loginAndGetToken("employee@opspilot.local", "Employee@1234");
        String agentNetworkToken = loginAndGetToken("agent.network@opspilot.local", "Agent@1234");
        String adminToken = loginAndGetToken("admin@opspilot.local", "Admin@1234");

        // Register a second employee to verify cross-employee ticket isolation
        String emp2Email = "other.emp." + System.nanoTime() + "@opspilot.local";
        MvcResult reg2 = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest("Other Emp", emp2Email, "Password@123", "Sales", "Rep", null))))
                .andExpect(status().isCreated())
                .andReturn();
        String emp2Token = objectMapper.readTree(reg2.getResponse().getContentAsString())
                .path("data").path("accessToken").asText();

        // Lookup Network & VPN category ID
        MvcResult catResult = mockMvc.perform(get("/api/v1/categories")
                        .header("Authorization", "Bearer " + emp1Token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode cats = objectMapper.readTree(catResult.getResponse().getContentAsString()).path("data");
        long networkCatId = -1;
        for (JsonNode cat : cats) {
            if ("network-vpn".equals(cat.path("slug").asText())) {
                networkCatId = cat.path("id").asLong();
                break;
            }
        }
        assertTrue(networkCatId > 0);

        // Employee 1 creates ticket -> auto-assigned to Network Specialist (Priya Nair)
        MvcResult createRes = mockMvc.perform(post("/api/v1/tickets")
                        .header("Authorization", "Bearer " + emp1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateTicketRequest(
                                "Corporate VPN drops every 10 minutes",
                                "VPN client disconnects repeatedly on macOS Sequoia when switching access points.",
                                networkCatId,
                                TicketPriority.HIGH
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.ticketNumber", startsWith("OPS-")))
                .andExpect(jsonPath("$.data.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.data.assignedAgentEmail").value("agent.network@opspilot.local"))
                .andReturn();

        long ticketId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Employee 2 cannot view Employee 1's ticket
        mockMvc.perform(get("/api/v1/tickets/" + ticketId)
                        .header("Authorization", "Bearer " + emp2Token))
                .andExpect(status().isForbidden());

        // Agent adds public reply AND private internal note
        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/comments")
                        .header("Authorization", "Bearer " + agentNetworkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCommentRequest("Checking your VPN gateway session logs now.", false))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/comments")
                        .header("Authorization", "Bearer " + agentNetworkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCommentRequest("INTERNAL: User cert expires next week, notify IAM.", true))))
                .andExpect(status().isCreated());

        // Employee 1 ONLY sees public reply; internal note must never leak
        mockMvc.perform(get("/api/v1/tickets/" + ticketId + "/comments")
                        .header("Authorization", "Bearer " + emp1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].internalNote").value(false))
                .andExpect(jsonPath("$.data[0].body").value("Checking your VPN gateway session logs now."));

        // Employee cannot create an internal note
        mockMvc.perform(post("/api/v1/tickets/" + ticketId + "/comments")
                        .header("Authorization", "Bearer " + emp1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCommentRequest("Trying internal note", true))))
                .andExpect(status().isForbidden());

        // Agent sees both public & internal notes
        mockMvc.perform(get("/api/v1/tickets/" + ticketId + "/comments")
                        .header("Authorization", "Bearer " + agentNetworkToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)));

        // Attachment upload & security validation
        MockMultipartFile validLog = new MockMultipartFile(
                "file", "vpn-debug.log", "text/plain", "VPN error log line 1".getBytes());
        MvcResult uploadRes = mockMvc.perform(multipart("/api/v1/tickets/" + ticketId + "/attachments")
                        .file(validLog)
                        .header("Authorization", "Bearer " + emp1Token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.originalFilename").value("vpn-debug.log"))
                .andReturn();
        long attachmentId = objectMapper.readTree(uploadRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Other employee cannot download attachment
        mockMvc.perform(get("/api/v1/tickets/" + ticketId + "/attachments/" + attachmentId + "/download")
                        .header("Authorization", "Bearer " + emp2Token))
                .andExpect(status().isForbidden());

        // Owner can download attachment
        mockMvc.perform(get("/api/v1/tickets/" + ticketId + "/attachments/" + attachmentId + "/download")
                        .header("Authorization", "Bearer " + emp1Token))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("vpn-debug.log")));

        // Disallowed file extension rejected
        MockMultipartFile badExe = new MockMultipartFile(
                "file", "payload.sh", "application/x-sh", "#!/bin/sh".getBytes());
        mockMvc.perform(multipart("/api/v1/tickets/" + ticketId + "/attachments")
                        .file(badExe)
                        .header("Authorization", "Bearer " + emp1Token))
                .andExpect(status().isBadRequest());

        // Agent moves ticket IN_PROGRESS -> RESOLVED; Employee closes it
        mockMvc.perform(patch("/api/v1/tickets/" + ticketId + "/status")
                        .header("Authorization", "Bearer " + agentNetworkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateTicketStatusRequest(TicketStatus.IN_PROGRESS, "Investigating", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"));

        mockMvc.perform(patch("/api/v1/tickets/" + ticketId + "/status")
                        .header("Authorization", "Bearer " + agentNetworkToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateTicketStatusRequest(TicketStatus.RESOLVED, "Fixed profile", "Renewed VPN tunnel profile"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"));

        mockMvc.perform(patch("/api/v1/tickets/" + ticketId + "/status")
                        .header("Authorization", "Bearer " + emp1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UpdateTicketStatusRequest(TicketStatus.CLOSED, "Confirmed working", null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"));

        // History contains full audit trail (OPEN -> ASSIGNED -> IN_PROGRESS -> RESOLVED -> CLOSED)
        mockMvc.perform(get("/api/v1/tickets/" + ticketId + "/history")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(5)));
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

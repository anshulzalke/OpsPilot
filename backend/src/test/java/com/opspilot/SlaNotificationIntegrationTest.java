package com.opspilot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opspilot.dto.request.CreateTicketRequest;
import com.opspilot.dto.request.LoginRequest;
import com.opspilot.entity.SlaTracking;
import com.opspilot.entity.enums.TicketPriority;
import com.opspilot.escalation.EscalationService;
import com.opspilot.repository.SlaTrackingRepository;
import com.opspilot.sla.SlaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SlaNotificationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SlaTrackingRepository slaTrackingRepository;

    @Autowired
    private SlaService slaService;

    @Autowired
    private EscalationService escalationService;

    @MockitoBean
    private JavaMailSenderImpl javaMailSender;

    @Test
    void slaTrackingEscalationDeduplicationNotificationsAndEmailFailureIsolation() throws Exception {
        // Even if mail throws, ticket creation & notifications must succeed
        doThrow(new MailSendException("SMTP offline")).when(javaMailSender).send(any(SimpleMailMessage.class));

        String empToken = loginAndGetToken("employee@opspilot.local", "Employee@1234");
        String adminToken = loginAndGetToken("admin@opspilot.local", "Admin@1234");

        // Resolve category id
        MvcResult catResult = mockMvc.perform(get("/api/v1/categories")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk())
                .andReturn();
        long catId = objectMapper.readTree(catResult.getResponse().getContentAsString())
                .path("data").get(0).path("id").asLong();

        // Create CRITICAL ticket
        MvcResult ticketRes = mockMvc.perform(post("/api/v1/tickets")
                        .header("Authorization", "Bearer " + empToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateTicketRequest(
                                "Production SSO Outage",
                                "Users cannot log into internal SSO gateway since 09:00 UTC.",
                                catId,
                                TicketPriority.CRITICAL
                        ))))
                .andExpect(status().isCreated())
                .andReturn();

        long ticketId = objectMapper.readTree(ticketRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Verify SLA tracking created & accessible via REST
        mockMvc.perform(get("/api/v1/sla/tickets/" + ticketId)
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.responseTargetMinutes").value(5))
                .andExpect(jsonPath("$.data.resolutionTargetMinutes").value(60))
                .andExpect(jsonPath("$.data.slaStatus").value("ON_TRACK"));

        // Backdate SLA due dates to simulate overdue breach
        SlaTracking tracking = slaTrackingRepository.findByTicketId(ticketId).orElseThrow();
        Instant past = Instant.now().minus(120, ChronoUnit.MINUTES);
        tracking.setCreatedAt(past.minus(60, ChronoUnit.MINUTES));
        tracking.setResponseDueAt(past);
        tracking.setResolutionDueAt(past);
        slaTrackingRepository.save(tracking);

        // Sweep SLAs & evaluate escalations once
        assertTrue(slaService.sweepActiveSlas() >= 1);
        int firstEscalations = escalationService.evaluateEscalations();
        assertTrue(firstEscalations >= 1);

        // Re-running escalation evaluation must NOT create duplicates
        int duplicateEscalations = escalationService.evaluateEscalations();
        assertEquals(0, duplicateEscalations);

        // Escalation history visible to Admin
        mockMvc.perform(get("/api/v1/escalations/tickets/" + ticketId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))));

        // Notifications created for employee & admin; employee can list and mark all read
        MvcResult notifRes = mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", not(empty())))
                .andReturn();
        JsonNode firstNotif = objectMapper.readTree(notifRes.getResponse().getContentAsString())
                .path("data").path("content").get(0);
        long notifId = firstNotif.path("id").asLong();

        mockMvc.perform(patch("/api/v1/notifications/" + notifId + "/read")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.read").value(true));

        mockMvc.perform(patch("/api/v1/notifications/read-all")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/notifications/unread-count")
                        .header("Authorization", "Bearer " + empToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.unreadCount").value(0));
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

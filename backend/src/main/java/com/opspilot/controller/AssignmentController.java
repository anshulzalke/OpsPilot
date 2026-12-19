package com.opspilot.controller;

import com.opspilot.dto.common.ApiResponse;
import com.opspilot.dto.request.AssignTicketRequest;
import com.opspilot.dto.request.UpdateAgentSkillsRequest;
import com.opspilot.dto.response.AgentSkillResponse;
import com.opspilot.dto.response.AssignmentResponse;
import com.opspilot.dto.response.TicketResponse;
import com.opspilot.security.UserPrincipal;
import com.opspilot.service.AssignmentService;
import com.opspilot.util.RequestMetaUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/assignments")
public class AssignmentController {

    private final AssignmentService assignmentService;

    public AssignmentController(AssignmentService assignmentService) {
        this.assignmentService = assignmentService;
    }

    @PostMapping("/tickets/{ticketId}/auto-assign")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<TicketResponse>> autoAssign(
            @PathVariable Long ticketId,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        TicketResponse response = assignmentService.autoAssignTicket(
                ticketId, principal, RequestMetaUtil.extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Ticket auto-assigned", response));
    }

    @PostMapping("/tickets/{ticketId}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<TicketResponse>> manualAssign(
            @PathVariable Long ticketId,
            @Valid @RequestBody AssignTicketRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        TicketResponse response = assignmentService.manualAssignTicket(
                ticketId, request, principal, RequestMetaUtil.extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Ticket assigned", response));
    }

    @PostMapping("/tickets/{ticketId}/claim")
    @PreAuthorize("hasRole('AGENT')")
    public ResponseEntity<ApiResponse<TicketResponse>> claim(
            @PathVariable Long ticketId,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        TicketResponse response = assignmentService.claimTicket(
                ticketId, principal, RequestMetaUtil.extractClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Ticket claimed", response));
    }

    @GetMapping("/tickets/{ticketId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<ApiResponse<List<AssignmentResponse>>> getHistory(
            @PathVariable Long ticketId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(assignmentService.getAssignmentHistory(ticketId, principal)));
    }

    @GetMapping("/agents/skills")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<AgentSkillResponse>>> listSkills() {
        return ResponseEntity.ok(ApiResponse.ok(assignmentService.listAllAgentSkills()));
    }

    @PutMapping("/agents/{agentId}/skills")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<AgentSkillResponse>>> updateSkills(
            @PathVariable Long agentId,
            @Valid @RequestBody UpdateAgentSkillsRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Agent skills updated",
                assignmentService.updateAgentSkills(agentId, request, principal.getId(),
                        RequestMetaUtil.extractClientIp(httpRequest))));
    }
}

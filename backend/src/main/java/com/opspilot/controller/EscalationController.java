package com.opspilot.controller;

import com.opspilot.dto.common.ApiResponse;
import com.opspilot.dto.common.PageResponse;
import com.opspilot.dto.request.UpdateEscalationRuleRequest;
import com.opspilot.dto.response.EscalationResponse;
import com.opspilot.dto.response.EscalationRuleResponse;
import com.opspilot.escalation.EscalationService;
import com.opspilot.security.UserPrincipal;
import com.opspilot.util.RequestMetaUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/escalations")
public class EscalationController {

    private final EscalationService escalationService;

    public EscalationController(EscalationService escalationService) {
        this.escalationService = escalationService;
    }

    @GetMapping("/rules")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<EscalationRuleResponse>>> listRules() {
        return ResponseEntity.ok(ApiResponse.ok(escalationService.listRules()));
    }

    @PutMapping("/rules/{level}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<EscalationRuleResponse>> updateRule(
            @PathVariable int level,
            @Valid @RequestBody UpdateEscalationRuleRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Escalation rule updated",
                escalationService.updateRule(level, request, principal.getId(),
                        RequestMetaUtil.extractClientIp(httpRequest))));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<ApiResponse<PageResponse<EscalationResponse>>> listEscalations(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                escalationService.listEscalations(PageRequest.of(page, Math.min(size, 50)))));
    }

    @GetMapping("/tickets/{ticketId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<ApiResponse<List<EscalationResponse>>> listByTicket(@PathVariable Long ticketId) {
        return ResponseEntity.ok(ApiResponse.ok(escalationService.listByTicket(ticketId)));
    }
}

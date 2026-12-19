package com.opspilot.controller;

import com.opspilot.dto.common.ApiResponse;
import com.opspilot.dto.request.UpdateSlaPolicyRequest;
import com.opspilot.dto.response.SlaPolicyResponse;
import com.opspilot.dto.response.SlaSummaryResponse;
import com.opspilot.dto.response.SlaTrackingResponse;
import com.opspilot.entity.enums.TicketPriority;
import com.opspilot.security.UserPrincipal;
import com.opspilot.sla.SlaService;
import com.opspilot.util.RequestMetaUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/sla")
public class SlaController {

    private final SlaService slaService;

    public SlaController(SlaService slaService) {
        this.slaService = slaService;
    }

    @GetMapping("/policies")
    @PreAuthorize("hasAnyRole('ADMIN', 'AGENT')")
    public ResponseEntity<ApiResponse<List<SlaPolicyResponse>>> listPolicies() {
        return ResponseEntity.ok(ApiResponse.ok(slaService.listPolicies()));
    }

    @PutMapping("/policies/{priority}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SlaPolicyResponse>> updatePolicy(
            @PathVariable TicketPriority priority,
            @Valid @RequestBody UpdateSlaPolicyRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok("SLA policy updated",
                slaService.updatePolicy(priority, request, principal.getId(),
                        RequestMetaUtil.extractClientIp(httpRequest))));
    }

    @GetMapping("/tickets/{ticketId}")
    public ResponseEntity<ApiResponse<SlaTrackingResponse>> getTicketSla(
            @PathVariable Long ticketId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(slaService.getTicketSla(ticketId, principal)));
    }

    @GetMapping("/summary")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SlaSummaryResponse>> getSummary() {
        return ResponseEntity.ok(ApiResponse.ok(slaService.getComplianceSummary()));
    }
}

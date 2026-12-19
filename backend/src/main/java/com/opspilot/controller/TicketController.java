package com.opspilot.controller;

import com.opspilot.dto.common.ApiResponse;
import com.opspilot.dto.common.PageResponse;
import com.opspilot.dto.request.CreateTicketRequest;
import com.opspilot.dto.request.UpdateTicketRequest;
import com.opspilot.dto.request.UpdateTicketStatusRequest;
import com.opspilot.dto.response.TicketResponse;
import com.opspilot.dto.response.TicketStatusHistoryResponse;
import com.opspilot.dto.response.TicketSummaryResponse;
import com.opspilot.entity.enums.TicketPriority;
import com.opspilot.entity.enums.TicketStatus;
import com.opspilot.security.UserPrincipal;
import com.opspilot.service.TicketService;
import com.opspilot.util.RequestMetaUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TicketResponse>> createTicket(
            @Valid @RequestBody CreateTicketRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        TicketResponse created = ticketService.createTicket(
                request, principal, RequestMetaUtil.extractClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Ticket created successfully", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<TicketResponse>>> listTickets(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String scope,
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) TicketPriority priority,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        Sort sort = "asc".equalsIgnoreCase(sortDir) ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, Math.min(size, 50), sort);
        return ResponseEntity.ok(ApiResponse.ok(
                ticketService.listTickets(principal, scope, status, priority, categoryId, search, pageable)));
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<TicketSummaryResponse>> getSummary(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(ticketService.getSummary(principal)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TicketResponse>> getTicket(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(ticketService.getTicket(id, principal)));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ApiResponse<TicketResponse>> updateTicket(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTicketRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Ticket updated",
                ticketService.updateTicket(id, request, principal, RequestMetaUtil.extractClientIp(httpRequest))));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<TicketResponse>> transitionStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTicketStatusRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Ticket status updated",
                ticketService.transitionStatus(id, request, principal, RequestMetaUtil.extractClientIp(httpRequest))));
    }

    @GetMapping("/{id}/history")
    public ResponseEntity<ApiResponse<List<TicketStatusHistoryResponse>>> getStatusHistory(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(ticketService.getStatusHistory(id, principal)));
    }
}

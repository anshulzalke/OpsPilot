package com.opspilot.service;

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
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface TicketService {

    TicketResponse createTicket(CreateTicketRequest request, UserPrincipal principal, String ipAddress);

    PageResponse<TicketResponse> listTickets(
            UserPrincipal principal,
            String scope,
            TicketStatus status,
            TicketPriority priority,
            Long categoryId,
            String search,
            Pageable pageable
    );

    TicketSummaryResponse getSummary(UserPrincipal principal);

    TicketResponse getTicket(Long ticketId, UserPrincipal principal);

    TicketResponse updateTicket(Long ticketId, UpdateTicketRequest request, UserPrincipal principal, String ipAddress);

    TicketResponse transitionStatus(Long ticketId, UpdateTicketStatusRequest request, UserPrincipal principal, String ipAddress);

    List<TicketStatusHistoryResponse> getStatusHistory(Long ticketId, UserPrincipal principal);
}

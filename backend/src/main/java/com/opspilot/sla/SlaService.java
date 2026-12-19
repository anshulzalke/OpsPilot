package com.opspilot.sla;

import com.opspilot.dto.request.UpdateSlaPolicyRequest;
import com.opspilot.dto.response.SlaPolicyResponse;
import com.opspilot.dto.response.SlaSummaryResponse;
import com.opspilot.dto.response.SlaTrackingResponse;
import com.opspilot.entity.enums.TicketPriority;
import com.opspilot.security.UserPrincipal;

import java.util.List;

public interface SlaService {

    List<SlaPolicyResponse> listPolicies();

    SlaPolicyResponse updatePolicy(TicketPriority priority, UpdateSlaPolicyRequest request, Long actorId, String ipAddress);

    SlaTrackingResponse getTicketSla(Long ticketId, UserPrincipal principal);

    SlaSummaryResponse getComplianceSummary();

    int sweepActiveSlas();
}

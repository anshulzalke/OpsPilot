package com.opspilot.escalation;

import com.opspilot.dto.common.PageResponse;
import com.opspilot.dto.request.UpdateEscalationRuleRequest;
import com.opspilot.dto.response.EscalationResponse;
import com.opspilot.dto.response.EscalationRuleResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface EscalationService {

    List<EscalationRuleResponse> listRules();

    EscalationRuleResponse updateRule(int level, UpdateEscalationRuleRequest request, Long actorId, String ipAddress);

    PageResponse<EscalationResponse> listEscalations(Pageable pageable);

    List<EscalationResponse> listByTicket(Long ticketId);

    int evaluateEscalations();
}

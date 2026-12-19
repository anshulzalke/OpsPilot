package com.opspilot.service;

import com.opspilot.dto.request.AssignTicketRequest;
import com.opspilot.dto.request.UpdateAgentSkillsRequest;
import com.opspilot.dto.response.AgentSkillResponse;
import com.opspilot.dto.response.AssignmentResponse;
import com.opspilot.dto.response.TicketResponse;
import com.opspilot.entity.Ticket;
import com.opspilot.entity.User;
import com.opspilot.security.UserPrincipal;

import java.util.List;
import java.util.Optional;

public interface AssignmentService {

    Optional<AssignmentResponse> autoAssignInternal(Ticket ticket, User actor, String ipAddress);

    TicketResponse autoAssignTicket(Long ticketId, UserPrincipal principal, String ipAddress);

    TicketResponse manualAssignTicket(Long ticketId, AssignTicketRequest request, UserPrincipal principal, String ipAddress);

    TicketResponse claimTicket(Long ticketId, UserPrincipal principal, String ipAddress);

    List<AssignmentResponse> getAssignmentHistory(Long ticketId, UserPrincipal principal);

    List<AgentSkillResponse> listAllAgentSkills();

    List<AgentSkillResponse> updateAgentSkills(Long agentId, UpdateAgentSkillsRequest request, Long actorId, String ipAddress);
}

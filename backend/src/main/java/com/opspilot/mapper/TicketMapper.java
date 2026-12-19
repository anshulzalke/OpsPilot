package com.opspilot.mapper;

import com.opspilot.dto.response.*;
import com.opspilot.entity.*;
import org.springframework.stereotype.Component;

@Component
public class TicketMapper {

    public TicketResponse toResponse(Ticket ticket) {
        User requester = ticket.getRequester();
        User agent = ticket.getAssignedAgent();
        return new TicketResponse(
                ticket.getId(),
                ticket.getTicketNumber(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getCategory().getId(),
                ticket.getCategory().getName(),
                ticket.getPriority(),
                ticket.getStatus(),
                requester.getId(),
                requester.getFullName(),
                requester.getEmail(),
                agent != null ? agent.getId() : null,
                agent != null ? agent.getFullName() : null,
                agent != null ? agent.getEmail() : null,
                ticket.getResolutionSummary(),
                ticket.getFirstRespondedAt(),
                ticket.getResolvedAt(),
                ticket.getClosedAt(),
                ticket.getReopenedCount(),
                ticket.getEscalationLevel(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }

    public TicketStatusHistoryResponse toHistoryResponse(TicketStatusHistory history) {
        return new TicketStatusHistoryResponse(
                history.getId(),
                history.getFromStatus(),
                history.getToStatus(),
                history.getChangedBy().getId(),
                history.getChangedBy().getFullName(),
                history.getReason(),
                history.getChangedAt()
        );
    }

    public AssignmentResponse toAssignmentResponse(Assignment assignment) {
        return new AssignmentResponse(
                assignment.getId(),
                assignment.getTicket().getId(),
                assignment.getAgent().getId(),
                assignment.getAgent().getFullName(),
                assignment.getAgent().getEmail(),
                assignment.getAssignedBy() != null ? assignment.getAssignedBy().getId() : null,
                assignment.getAssignedBy() != null ? assignment.getAssignedBy().getFullName() : "Smart Assignment Engine",
                assignment.getAssignmentType(),
                assignment.getScore(),
                assignment.getReason(),
                assignment.isActive(),
                assignment.getAssignedAt(),
                assignment.getUnassignedAt()
        );
    }

    public CommentResponse toCommentResponse(Comment comment) {
        return new CommentResponse(
                comment.getId(),
                comment.getTicket().getId(),
                comment.getAuthor().getId(),
                comment.getAuthor().getFullName(),
                comment.getAuthor().getRole().getName(),
                comment.getBody(),
                comment.isInternalNote(),
                comment.getCreatedAt()
        );
    }

    public AttachmentResponse toAttachmentResponse(Attachment attachment) {
        return new AttachmentResponse(
                attachment.getId(),
                attachment.getTicket().getId(),
                attachment.getUploadedBy().getId(),
                attachment.getUploadedBy().getFullName(),
                attachment.getOriginalFilename(),
                attachment.getContentType(),
                attachment.getFileSize(),
                attachment.getCreatedAt()
        );
    }

    public AgentSkillResponse toAgentSkillResponse(AgentSkill skill) {
        return new AgentSkillResponse(
                skill.getId(),
                skill.getAgent().getId(),
                skill.getAgent().getFullName(),
                skill.getCategory().getId(),
                skill.getCategory().getName(),
                skill.getProficiencyLevel()
        );
    }
}

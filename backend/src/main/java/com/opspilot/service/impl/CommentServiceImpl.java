package com.opspilot.service.impl;

import com.opspilot.dto.request.CreateCommentRequest;
import com.opspilot.dto.response.CommentResponse;
import com.opspilot.entity.Comment;
import com.opspilot.entity.Ticket;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.RoleName;
import com.opspilot.exception.ResourceNotFoundException;
import com.opspilot.mapper.TicketMapper;
import com.opspilot.repository.CommentRepository;
import com.opspilot.repository.TicketRepository;
import com.opspilot.repository.UserRepository;
import com.opspilot.security.TicketAccessValidator;
import com.opspilot.security.UserPrincipal;
import com.opspilot.service.CommentService;
import com.opspilot.service.TicketLifecycleHook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final TicketAccessValidator accessValidator;
    private final TicketMapper ticketMapper;
    private final List<TicketLifecycleHook> lifecycleHooks;

    public CommentServiceImpl(
            CommentRepository commentRepository,
            TicketRepository ticketRepository,
            UserRepository userRepository,
            TicketAccessValidator accessValidator,
            TicketMapper ticketMapper,
            List<TicketLifecycleHook> lifecycleHooks
    ) {
        this.commentRepository = commentRepository;
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.accessValidator = accessValidator;
        this.ticketMapper = ticketMapper;
        this.lifecycleHooks = lifecycleHooks;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CommentResponse> listComments(Long ticketId, UserPrincipal principal) {
        Ticket ticket = ticketRepository.findDetailById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        accessValidator.assertCanView(ticket, principal);

        List<Comment> comments = accessValidator.canSeeInternalNotes(principal)
                ? commentRepository.findByTicketIdOrderByCreatedAtAsc(ticketId)
                : commentRepository.findByTicketIdAndInternalNoteFalseOrderByCreatedAtAsc(ticketId);

        return comments.stream()
                .map(ticketMapper::toCommentResponse)
                .toList();
    }

    @Override
    @Transactional
    public CommentResponse addComment(Long ticketId, CreateCommentRequest request, UserPrincipal principal) {
        Ticket ticket = ticketRepository.findDetailById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        accessValidator.assertCanPostComment(ticket, principal, request.internalNote());

        User author = userRepository.findWithRoleById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Author not found"));

        Comment comment = new Comment();
        comment.setTicket(ticket);
        comment.setAuthor(author);
        comment.setBody(request.body().trim());
        comment.setInternalNote(request.internalNote());

        Comment saved = commentRepository.save(comment);

        if (!saved.isInternalNote()
                && author.getRole().getName() == RoleName.AGENT
                && ticket.getFirstRespondedAt() == null) {
            ticket.setFirstRespondedAt(Instant.now());
            ticketRepository.save(ticket);
        }

        if (!saved.isInternalNote()) {
            lifecycleHooks.forEach(hook -> hook.onPublicReply(ticket, saved));
        }

        return ticketMapper.toCommentResponse(saved);
    }
}

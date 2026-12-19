package com.opspilot.service.impl;

import com.opspilot.audit.AuditService;
import com.opspilot.dto.common.PageResponse;
import com.opspilot.dto.request.CreateTicketRequest;
import com.opspilot.dto.request.UpdateTicketRequest;
import com.opspilot.dto.request.UpdateTicketStatusRequest;
import com.opspilot.dto.response.TicketResponse;
import com.opspilot.dto.response.TicketStatusHistoryResponse;
import com.opspilot.dto.response.TicketSummaryResponse;
import com.opspilot.entity.Category;
import com.opspilot.entity.SystemSetting;
import com.opspilot.entity.Ticket;
import com.opspilot.entity.User;
import com.opspilot.entity.enums.AuditAction;
import com.opspilot.entity.enums.RoleName;
import com.opspilot.entity.enums.TicketPriority;
import com.opspilot.entity.enums.TicketStatus;
import com.opspilot.exception.BusinessException;
import com.opspilot.exception.ResourceNotFoundException;
import com.opspilot.mapper.TicketMapper;
import com.opspilot.repository.*;
import com.opspilot.security.TicketAccessValidator;
import com.opspilot.security.UserPrincipal;
import com.opspilot.service.AssignmentService;
import com.opspilot.service.TicketLifecycleHook;
import com.opspilot.service.TicketService;
import com.opspilot.service.TicketStateMachineService;
import com.opspilot.util.TicketNumberGenerator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;

@Service
public class TicketServiceImpl implements TicketService {

    private static final EnumSet<TicketStatus> OPEN_LIKE_STATUSES =
            EnumSet.of(TicketStatus.OPEN, TicketStatus.ASSIGNED, TicketStatus.REOPENED);
    private static final EnumSet<TicketStatus> IN_PROGRESS_STATUSES =
            EnumSet.of(TicketStatus.IN_PROGRESS, TicketStatus.PENDING);
    private static final EnumSet<TicketStatus> UNASSIGNED_ELIGIBLE =
            EnumSet.of(TicketStatus.OPEN, TicketStatus.REOPENED);

    private final TicketRepository ticketRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final TicketStatusHistoryRepository historyRepository;
    private final SystemSettingRepository settingRepository;
    private final TicketNumberGenerator ticketNumberGenerator;
    private final TicketStateMachineService stateMachineService;
    private final AssignmentService assignmentService;
    private final TicketAccessValidator accessValidator;
    private final TicketMapper ticketMapper;
    private final AuditService auditService;
    private final List<TicketLifecycleHook> lifecycleHooks;

    public TicketServiceImpl(
            TicketRepository ticketRepository,
            CategoryRepository categoryRepository,
            UserRepository userRepository,
            TicketStatusHistoryRepository historyRepository,
            SystemSettingRepository settingRepository,
            TicketNumberGenerator ticketNumberGenerator,
            TicketStateMachineService stateMachineService,
            AssignmentService assignmentService,
            TicketAccessValidator accessValidator,
            TicketMapper ticketMapper,
            AuditService auditService,
            List<TicketLifecycleHook> lifecycleHooks
    ) {
        this.ticketRepository = ticketRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.historyRepository = historyRepository;
        this.settingRepository = settingRepository;
        this.ticketNumberGenerator = ticketNumberGenerator;
        this.stateMachineService = stateMachineService;
        this.assignmentService = assignmentService;
        this.accessValidator = accessValidator;
        this.ticketMapper = ticketMapper;
        this.auditService = auditService;
        this.lifecycleHooks = lifecycleHooks;
    }

    @Override
    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request, UserPrincipal principal, String ipAddress) {
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        if (!category.isActive()) {
            throw new BusinessException("Selected category is inactive", HttpStatus.BAD_REQUEST);
        }

        User requester = userRepository.findWithRoleById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Requester not found"));

        Ticket ticket = new Ticket();
        ticket.setTicketNumber(ticketNumberGenerator.nextTicketNumber());
        ticket.setTitle(request.title().trim());
        ticket.setDescription(request.description().trim());
        ticket.setCategory(category);
        ticket.setPriority(request.priority() != null ? request.priority() : category.getDefaultPriority());
        ticket.setStatus(TicketStatus.OPEN);
        ticket.setRequester(requester);

        Ticket saved = ticketRepository.save(ticket);
        stateMachineService.recordInitialStatus(saved, requester, "Ticket created");

        auditService.log(requester, requester.getEmail(), AuditAction.TICKET_CREATED,
                "Ticket", saved.getTicketNumber(),
                "Created ticket [" + saved.getPriority() + "] " + saved.getTitle(), ipAddress);

        lifecycleHooks.forEach(hook -> hook.onTicketCreated(saved));

        if (isAutoAssignmentEnabled()) {
            assignmentService.autoAssignInternal(saved, requester, ipAddress);
        }

        Ticket refreshed = ticketRepository.findDetailById(saved.getId()).orElse(saved);
        return ticketMapper.toResponse(refreshed);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TicketResponse> listTickets(
            UserPrincipal principal,
            String scope,
            TicketStatus status,
            TicketPriority priority,
            Long categoryId,
            String search,
            Pageable pageable
    ) {
        Long requesterId = null;
        Long assignedAgentId = null;
        boolean unassignedOnly = false;
        TicketStatus effectiveStatus = status;

        if (principal.getRole() == RoleName.EMPLOYEE) {
            requesterId = principal.getId();
        } else if (principal.getRole() == RoleName.AGENT) {
            if ("unassigned".equalsIgnoreCase(scope)) {
                unassignedOnly = true;
                if (effectiveStatus == null) {
                    effectiveStatus = TicketStatus.OPEN;
                }
            } else {
                assignedAgentId = principal.getId();
            }
        } else if (principal.getRole() == RoleName.ADMIN && "unassigned".equalsIgnoreCase(scope)) {
            unassignedOnly = true;
        }

        String cleanSearch = (search == null || search.isBlank()) ? null : search.trim();
        Page<TicketResponse> page = ticketRepository.searchTickets(
                requesterId, assignedAgentId, unassignedOnly, effectiveStatus, priority, categoryId, cleanSearch, pageable
        ).map(ticketMapper::toResponse);

        return PageResponse.from(page);
    }

    @Override
    @Transactional(readOnly = true)
    public TicketSummaryResponse getSummary(UserPrincipal principal) {
        if (principal.getRole() == RoleName.EMPLOYEE) {
            Long id = principal.getId();
            return new TicketSummaryResponse(
                    ticketRepository.countByRequesterId(id),
                    ticketRepository.countByRequesterIdAndStatusIn(id, OPEN_LIKE_STATUSES),
                    ticketRepository.countByRequesterIdAndStatusIn(id, IN_PROGRESS_STATUSES),
                    ticketRepository.countByRequesterIdAndStatusIn(id, EnumSet.of(TicketStatus.RESOLVED)),
                    ticketRepository.countByRequesterIdAndStatusIn(id, EnumSet.of(TicketStatus.CLOSED)),
                    0
            );
        }
        if (principal.getRole() == RoleName.AGENT) {
            Long id = principal.getId();
            return new TicketSummaryResponse(
                    ticketRepository.countByAssignedAgentId(id),
                    ticketRepository.countByAssignedAgentIdAndStatusIn(id, OPEN_LIKE_STATUSES),
                    ticketRepository.countByAssignedAgentIdAndStatusIn(id, IN_PROGRESS_STATUSES),
                    ticketRepository.countByAssignedAgentIdAndStatusIn(id, EnumSet.of(TicketStatus.RESOLVED)),
                    ticketRepository.countByAssignedAgentIdAndStatusIn(id, EnumSet.of(TicketStatus.CLOSED)),
                    ticketRepository.countByAssignedAgentIsNullAndStatusIn(UNASSIGNED_ELIGIBLE)
            );
        }
        return new TicketSummaryResponse(
                ticketRepository.count(),
                ticketRepository.countByStatusIn(OPEN_LIKE_STATUSES),
                ticketRepository.countByStatusIn(IN_PROGRESS_STATUSES),
                ticketRepository.countByStatusIn(EnumSet.of(TicketStatus.RESOLVED)),
                ticketRepository.countByStatusIn(EnumSet.of(TicketStatus.CLOSED)),
                ticketRepository.countByAssignedAgentIsNullAndStatusIn(UNASSIGNED_ELIGIBLE)
        );
    }

    @Override
    @Transactional(readOnly = true)
    public TicketResponse getTicket(Long ticketId, UserPrincipal principal) {
        Ticket ticket = ticketRepository.findDetailById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        accessValidator.assertCanView(ticket, principal);
        return ticketMapper.toResponse(ticket);
    }

    @Override
    @Transactional
    public TicketResponse updateTicket(Long ticketId, UpdateTicketRequest request, UserPrincipal principal, String ipAddress) {
        Ticket ticket = ticketRepository.findDetailById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        accessValidator.assertCanModifyTicketFields(ticket, principal);

        if (EnumSet.of(TicketStatus.CLOSED, TicketStatus.CANCELLED).contains(ticket.getStatus())) {
            throw new BusinessException("Cannot edit a closed or cancelled ticket", HttpStatus.BAD_REQUEST);
        }

        if (request.title() != null && !request.title().isBlank()) {
            ticket.setTitle(request.title().trim());
        }
        if (request.description() != null && !request.description().isBlank()) {
            ticket.setDescription(request.description().trim());
        }
        if (request.categoryId() != null) {
            Category category = categoryRepository.findById(request.categoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
            ticket.setCategory(category);
        }
        if (request.priority() != null && principal.getRole() == RoleName.ADMIN) {
            ticket.setPriority(request.priority());
        }

        Ticket saved = ticketRepository.save(ticket);
        return ticketMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public TicketResponse transitionStatus(Long ticketId, UpdateTicketStatusRequest request, UserPrincipal principal, String ipAddress) {
        Ticket ticket = ticketRepository.findDetailById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        accessValidator.assertCanView(ticket, principal);

        User actor = userRepository.findWithRoleById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        TicketStatus previous = ticket.getStatus();
        stateMachineService.transition(
                ticket,
                request.status(),
                actor,
                principal.getRole(),
                request.reason(),
                request.resolutionSummary()
        );

        Ticket saved = ticketRepository.save(ticket);
        auditService.log(actor, actor.getEmail(), AuditAction.TICKET_STATUS_CHANGED,
                "Ticket", saved.getTicketNumber(),
                "Status changed from " + previous + " to " + saved.getStatus(), ipAddress);

        lifecycleHooks.forEach(hook -> hook.onTicketStatusChanged(saved, previous, saved.getStatus()));
        return ticketMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketStatusHistoryResponse> getStatusHistory(Long ticketId, UserPrincipal principal) {
        Ticket ticket = ticketRepository.findDetailById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
        accessValidator.assertCanView(ticket, principal);

        return historyRepository.findByTicketIdOrderByChangedAtAsc(ticketId).stream()
                .map(ticketMapper::toHistoryResponse)
                .toList();
    }

    private boolean isAutoAssignmentEnabled() {
        return settingRepository.findById("auto_assignment_enabled")
                .map(SystemSetting::getSettingValue)
                .map(Boolean::parseBoolean)
                .orElse(true);
    }
}

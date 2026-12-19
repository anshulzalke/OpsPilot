package com.opspilot.repository;

import com.opspilot.entity.Ticket;
import com.opspilot.entity.enums.TicketPriority;
import com.opspilot.entity.enums.TicketStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    @EntityGraph(attributePaths = {"category", "requester", "requester.role", "assignedAgent", "assignedAgent.role"})
    Optional<Ticket> findDetailById(Long id);

    @EntityGraph(attributePaths = {"category", "requester", "assignedAgent"})
    @Query("""
            SELECT t FROM Ticket t
            WHERE (:requesterId IS NULL OR t.requester.id = :requesterId)
              AND (:assignedAgentId IS NULL OR t.assignedAgent.id = :assignedAgentId)
              AND (:unassignedOnly = false OR t.assignedAgent IS NULL)
              AND (:status IS NULL OR t.status = :status)
              AND (:priority IS NULL OR t.priority = :priority)
              AND (:categoryId IS NULL OR t.category.id = :categoryId)
              AND (:search IS NULL OR LOWER(t.ticketNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(t.title) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Ticket> searchTickets(
            @Param("requesterId") Long requesterId,
            @Param("assignedAgentId") Long assignedAgentId,
            @Param("unassignedOnly") boolean unassignedOnly,
            @Param("status") TicketStatus status,
            @Param("priority") TicketPriority priority,
            @Param("categoryId") Long categoryId,
            @Param("search") String search,
            Pageable pageable
    );

    @Query("""
            SELECT t.assignedAgent.id, COUNT(t.id)
            FROM Ticket t
            WHERE t.assignedAgent.id IN :agentIds
              AND t.status IN :activeStatuses
            GROUP BY t.assignedAgent.id
            """)
    List<Object[]> countActiveTicketsByAgentIds(
            @Param("agentIds") Collection<Long> agentIds,
            @Param("activeStatuses") Collection<TicketStatus> activeStatuses
    );

    long countByRequesterId(Long requesterId);

    long countByRequesterIdAndStatusIn(Long requesterId, Collection<TicketStatus> statuses);

    long countByAssignedAgentId(Long agentId);

    long countByAssignedAgentIdAndStatusIn(Long agentId, Collection<TicketStatus> statuses);

    long countByAssignedAgentIsNullAndStatusIn(Collection<TicketStatus> statuses);

    long countByStatusIn(Collection<TicketStatus> statuses);
}

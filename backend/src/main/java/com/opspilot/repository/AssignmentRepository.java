package com.opspilot.repository;

import com.opspilot.entity.Assignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    @EntityGraph(attributePaths = {"agent", "assignedBy"})
    List<Assignment> findByTicketIdOrderByAssignedAtDesc(Long ticketId);

    @Modifying
    @Query("""
            UPDATE Assignment a
            SET a.active = false, a.unassignedAt = :now
            WHERE a.ticket.id = :ticketId AND a.active = true
            """)
    int deactivateActiveForTicket(@Param("ticketId") Long ticketId, @Param("now") Instant now);
}

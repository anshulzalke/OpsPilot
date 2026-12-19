package com.opspilot.repository;

import com.opspilot.entity.SlaTracking;
import com.opspilot.entity.enums.SlaStatus;
import com.opspilot.entity.enums.TicketStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SlaTrackingRepository extends JpaRepository<SlaTracking, Long> {

    @EntityGraph(attributePaths = {"slaPolicy", "ticket"})
    Optional<SlaTracking> findByTicketId(Long ticketId);

    @EntityGraph(attributePaths = {"slaPolicy", "ticket", "ticket.assignedAgent", "ticket.requester"})
    @Query("""
            SELECT st FROM SlaTracking st
            WHERE st.ticket.status NOT IN :terminalStatuses
              AND st.slaStatus <> com.opspilot.entity.enums.SlaStatus.PAUSED
            """)
    List<SlaTracking> findActiveNonPaused(@Param("terminalStatuses") Collection<TicketStatus> terminalStatuses);

    long countBySlaStatus(SlaStatus status);

    @Query("""
            SELECT COUNT(st) FROM SlaTracking st
            WHERE st.slaStatus <> com.opspilot.entity.enums.SlaStatus.BREACHED
              AND (st.responseBreached = true OR st.resolutionBreached = true)
            """)
    long countBreachedAny();

    long countByResponseBreachedTrueOrResolutionBreachedTrue();
}

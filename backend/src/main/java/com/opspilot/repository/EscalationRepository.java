package com.opspilot.repository;

import com.opspilot.entity.Escalation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EscalationRepository extends JpaRepository<Escalation, Long> {

    boolean existsByTicketIdAndEscalationLevel(Long ticketId, int escalationLevel);

    @EntityGraph(attributePaths = {"ticket", "notifiedUser"})
    List<Escalation> findByTicketIdOrderByEscalationLevelAsc(Long ticketId);

    @EntityGraph(attributePaths = {"ticket", "notifiedUser"})
    Page<Escalation> findAllByOrderByEscalatedAtDesc(Pageable pageable);
}

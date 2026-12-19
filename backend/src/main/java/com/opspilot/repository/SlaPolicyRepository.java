package com.opspilot.repository;

import com.opspilot.entity.SlaPolicy;
import com.opspilot.entity.enums.TicketPriority;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SlaPolicyRepository extends JpaRepository<SlaPolicy, Long> {

    Optional<SlaPolicy> findByPriority(TicketPriority priority);

    List<SlaPolicy> findAllByOrderByResponseTargetMinutesAsc();
}

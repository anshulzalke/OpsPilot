package com.opspilot.repository;

import com.opspilot.entity.EscalationRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EscalationRuleRepository extends JpaRepository<EscalationRule, Long> {

    List<EscalationRule> findByActiveTrueOrderByEscalationLevelAsc();

    List<EscalationRule> findAllByOrderByEscalationLevelAsc();

    Optional<EscalationRule> findByEscalationLevel(int escalationLevel);
}

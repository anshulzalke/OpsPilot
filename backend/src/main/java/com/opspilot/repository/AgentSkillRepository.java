package com.opspilot.repository;

import com.opspilot.entity.AgentSkill;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AgentSkillRepository extends JpaRepository<AgentSkill, Long> {

    @EntityGraph(attributePaths = {"agent", "category"})
    List<AgentSkill> findByCategoryId(Long categoryId);

    @EntityGraph(attributePaths = {"agent", "category"})
    List<AgentSkill> findByAgentId(Long agentId);

    @EntityGraph(attributePaths = {"agent", "category"})
    List<AgentSkill> findAllByOrderByAgentIdAsc();

    void deleteByAgentId(Long agentId);
}

package com.opspilot.repository;

import com.opspilot.entity.AuditLog;
import com.opspilot.entity.enums.AuditAction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @EntityGraph(attributePaths = "actor")
    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:action IS NULL OR a.action = :action)
              AND (:entityType IS NULL OR LOWER(a.entityType) = LOWER(:entityType))
              AND (:search IS NULL OR LOWER(COALESCE(a.actorEmail, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(a.details, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(a.entityId, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<AuditLog> searchLogs(
            @Param("action") AuditAction action,
            @Param("entityType") String entityType,
            @Param("search") String search,
            Pageable pageable
    );
}

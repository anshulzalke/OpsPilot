package com.opspilot.repository;

import com.opspilot.entity.User;
import com.opspilot.entity.enums.RoleName;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @EntityGraph(attributePaths = "role")
    Optional<User> findByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "role")
    Optional<User> findWithRoleById(Long id);

    boolean existsByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "role")
    @Query("""
            SELECT u FROM User u
            WHERE (:roleName IS NULL OR u.role.name = :roleName)
              AND (:active IS NULL OR u.active = :active)
              AND (:search IS NULL OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(COALESCE(u.department, '')) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<User> searchUsers(
            @Param("roleName") RoleName roleName,
            @Param("active") Boolean active,
            @Param("search") String search,
            Pageable pageable
    );

    @EntityGraph(attributePaths = "role")
    List<User> findByRoleNameAndActiveTrue(RoleName roleName);
}

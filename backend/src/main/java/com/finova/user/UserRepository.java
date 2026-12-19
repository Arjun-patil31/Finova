package com.finova.user;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    long countByRoles_Name(RoleName roleName);

    @Query("""
            SELECT DISTINCT u FROM User u
            JOIN u.roles r
            WHERE (:roleName IS NULL OR r.name = :roleName)
              AND (LOWER(u.firstName) LIKE :searchPattern
                   OR LOWER(u.lastName) LIKE :searchPattern
                   OR LOWER(u.email) LIKE :searchPattern)
            """)
    Page<User> searchUsers(
            @Param("roleName") RoleName roleName,
            @Param("searchPattern") String searchPattern,
            Pageable pageable
    );
}

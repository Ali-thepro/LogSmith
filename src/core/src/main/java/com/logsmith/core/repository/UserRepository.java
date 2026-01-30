package com.logsmith.core.repository;

import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByKeycloakId(String keycloakId);

    Optional<User> findByEmail(String email);

    @Query("SELECT u FROM User u JOIN u.tenants t WHERE t = :tenant")
    List<User> findByTenant(@Param("tenant") Tenant tenant);

    @Query("SELECT u FROM User u JOIN u.tenants t WHERE t.id = :tenantId")
    List<User> findByTenantId(@Param("tenantId") UUID tenantId);

    boolean existsByEmail(String email);

    boolean existsByKeycloakId(String keycloakId);
}

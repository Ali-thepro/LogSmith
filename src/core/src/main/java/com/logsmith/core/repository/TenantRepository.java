package com.logsmith.core.repository;

import com.logsmith.core.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface TenantRepository extends JpaRepository<Tenant, UUID> {

    Optional<Tenant> findByKeycloakOrgId(String keycloakOrgId);

    Optional<Tenant> findByAlias(String alias);

    Optional<Tenant> findByName(String name);

    boolean existsByAlias(String alias);

    boolean existsByName(String name);

    boolean existsByKeycloakOrgId(String keycloakOrgId);
}

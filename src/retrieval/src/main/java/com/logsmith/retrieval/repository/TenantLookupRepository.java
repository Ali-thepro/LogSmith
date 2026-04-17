package com.logsmith.retrieval.repository;

import com.logsmith.retrieval.entity.TenantLookup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TenantLookupRepository extends JpaRepository<TenantLookup, UUID> {
    Optional<TenantLookup> findByKeycloakOrgId(String keycloakOrgId);

    List<TenantLookup> findByIsActiveTrueAndColdRetentionDaysIsNotNull();
}

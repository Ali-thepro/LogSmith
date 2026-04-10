package com.logsmith.retrieval.repository;

import com.logsmith.retrieval.entity.ServiceLookup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ServiceLookupRepository extends JpaRepository<ServiceLookup, UUID> {
    boolean existsByIdAndTenantId(UUID id, UUID tenantId);
}

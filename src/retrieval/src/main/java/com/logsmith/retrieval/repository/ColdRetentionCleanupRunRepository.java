package com.logsmith.retrieval.repository;

import com.logsmith.retrieval.entity.ColdRetentionCleanupRun;
import com.logsmith.retrieval.entity.ColdRetentionCleanupStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.UUID;

public interface ColdRetentionCleanupRunRepository extends JpaRepository<ColdRetentionCleanupRun, UUID> {
    boolean existsByTenantIdAndStatusIn(UUID tenantId, Collection<ColdRetentionCleanupStatus> statuses);
}

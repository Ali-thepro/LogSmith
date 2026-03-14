package com.logsmith.core.repository;

import com.logsmith.core.entity.IngestionKey;
import com.logsmith.core.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IngestionKeyRepository extends JpaRepository<IngestionKey, UUID> {

    List<IngestionKey> findByTenant(Tenant tenant);

    List<IngestionKey> findByTenantAndLogServiceId(Tenant tenant, UUID logServiceId);

    Optional<IngestionKey> findByKeyHash(String keyHash);

    @Query("SELECT k.logService.id, COUNT(k) FROM IngestionKey k WHERE k.tenant = :tenant GROUP BY k.logService.id")
    List<Object[]> countByTenantGroupedByServiceId(@Param("tenant") Tenant tenant);
}

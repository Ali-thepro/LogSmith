package com.logsmith.core.repository;

import com.logsmith.core.entity.IngestionKey;
import com.logsmith.core.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IngestionKeyRepository extends JpaRepository<IngestionKey, UUID> {

    List<IngestionKey> findByTenant(Tenant tenant);

    Optional<IngestionKey> findByKeyHash(String keyHash);
}

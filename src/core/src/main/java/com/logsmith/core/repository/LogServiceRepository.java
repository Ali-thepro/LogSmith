package com.logsmith.core.repository;

import com.logsmith.core.entity.LogService;
import com.logsmith.core.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LogServiceRepository extends JpaRepository<LogService, UUID> {

    List<LogService> findByTenant(Tenant tenant);

    Optional<LogService> findByIdAndTenant(UUID id, Tenant tenant);

    boolean existsByNameAndTenant(String name, Tenant tenant);

    LogService findLogServiceById(UUID id);
}

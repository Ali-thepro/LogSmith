package com.logsmith.core.repository;

import com.logsmith.core.entity.AlertRule;
import com.logsmith.core.entity.AlertStatus;
import com.logsmith.core.entity.Tenant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface AlertRuleRepository extends JpaRepository<AlertRule, UUID> {

    @Query("SELECT r.id FROM AlertRule r WHERE r.tenant = :tenant")
    Page<UUID> findIdsByTenant(@Param("tenant") Tenant tenant, Pageable pageable);

    @Query("SELECT DISTINCT r FROM AlertRule r " +
           "LEFT JOIN FETCH r.tenant " +
           "LEFT JOIN FETCH r.logService " +
           "LEFT JOIN FETCH r.channels " +
           "WHERE r.id IN :ids")
    List<AlertRule> findAllByIdWithRelations(@Param("ids") List<UUID> ids);

    @EntityGraph(attributePaths = {"tenant", "logService", "channels"})
    Optional<AlertRule> findByIdAndTenant(UUID id, Tenant tenant);

    boolean existsByNameAndTenant(String name, Tenant tenant);

    @Query("SELECT DISTINCT r FROM AlertRule r " +
           "LEFT JOIN FETCH r.tenant " +
           "LEFT JOIN FETCH r.logService " +
           "LEFT JOIN FETCH r.channels " +
           "WHERE r.status = :status")
    List<AlertRule> findByStatusWithRelations(@Param("status") AlertStatus status);
}

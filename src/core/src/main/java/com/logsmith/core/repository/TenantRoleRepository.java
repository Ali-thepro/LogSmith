package com.logsmith.core.repository;

import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.TenantRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TenantRoleRepository extends JpaRepository<TenantRole, UUID> {

    List<TenantRole> findByTenant(Tenant tenant);

    @Query("SELECT tr FROM TenantRole tr WHERE tr.tenant.id = :tenantId")
    List<TenantRole> findByTenantId(@Param("tenantId") UUID tenantId);

    Optional<TenantRole> findByTenantAndName(Tenant tenant, String name);

    @Query("SELECT tr FROM TenantRole tr WHERE tr.tenant.id = :tenantId AND tr.name = :name")
    Optional<TenantRole> findByTenantIdAndName(@Param("tenantId") UUID tenantId, @Param("name") String name);

    boolean existsByTenantAndName(Tenant tenant, String name);

    boolean existsByName(String name);
}

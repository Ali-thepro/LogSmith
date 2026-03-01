package com.logsmith.core.repository;

import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.TenantRole;
import com.logsmith.core.entity.User;
import com.logsmith.core.entity.UserTenantRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface UserTenantRoleRepository extends JpaRepository<UserTenantRole, UUID> {

    List<UserTenantRole> findByUserAndTenant(User user, Tenant tenant);

    @Query("SELECT utr FROM UserTenantRole utr WHERE utr.user.id = :userId AND utr.tenant.id = :tenantId")
    List<UserTenantRole> findByUserIdAndTenantId(@Param("userId") UUID userId, @Param("tenantId") UUID tenantId);

    @Query("SELECT utr FROM UserTenantRole utr " +
            "JOIN FETCH utr.tenantRole tr " +
            "JOIN FETCH tr.permissions " +
            "WHERE utr.user.keycloakId = :keycloakUserId")
    List<UserTenantRole> findByUserKeycloakIdWithPermissions(@Param("keycloakUserId") String keycloakUserId);

    boolean existsByUserAndTenantAndTenantRole(User user, Tenant tenant, TenantRole tenantRole);

    void deleteByUserAndTenantAndTenantRole(User user, Tenant tenant, TenantRole tenantRole);

    long countByUserAndTenant(User user, Tenant tenant);

    void deleteByTenantRole(TenantRole tenantRole);
}

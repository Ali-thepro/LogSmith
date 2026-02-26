package com.logsmith.core.security;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public record TenantContext(
        String tenantId,
        String tenantAlias,
        String userId,
        String email,
        List<TenantInfo> tenants,
        List<String> roles,
        Set<String> permissions
) {
    public TenantContext {
        tenants = tenants != null ? List.copyOf(tenants) : Collections.emptyList();
        roles = roles != null ? List.copyOf(roles) : Collections.emptyList();
        permissions = permissions != null ? Set.copyOf(permissions) : Collections.emptySet();
    }

    /**
     * Backward-compatible constructor for single tenant scenarios without RBAC.
     */
    public TenantContext(String tenantId, String tenantAlias, String userId, String email) {
        this(
                tenantId,
                tenantAlias,
                userId,
                email,
                tenantId != null && tenantAlias != null
                        ? List.of(new TenantInfo(tenantId, tenantAlias))
                        : Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptySet()
        );
    }

    /**
     * Constructor with tenants but without RBAC info.
     */
    public TenantContext(String tenantId, String tenantAlias, String userId, String email,
                         List<TenantInfo> tenants) {
        this(tenantId, tenantAlias, userId, email, tenants,
                Collections.emptyList(), Collections.emptySet());
    }

    public static TenantContext empty() {
        return new TenantContext(null, null, null, null,
                Collections.emptyList(), Collections.emptyList(), Collections.emptySet());
    }

    public boolean isAuthenticated() {
        return userId != null && email != null;
    }

    public boolean hasTenant() {
        return tenantId != null;
    }

    public boolean hasMultipleTenants() {
        return tenants.size() > 1;
    }

    public boolean belongsToTenant(String tenantId) {
        return tenants.stream().anyMatch(t -> t.tenantId().equals(tenantId));
    }

    public boolean hasPermission(String permission) {
        return permissions.contains(permission);
    }

    public boolean hasAnyPermission(String... permissionNames) {
        for (String perm : permissionNames) {
            if (permissions.contains(perm)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasAllPermissions(String... permissionNames) {
        for (String perm : permissionNames) {
            if (!permissions.contains(perm)) {
                return false;
            }
        }
        return true;
    }

    public boolean isAdmin() {
        return roles.contains("ADMIN");
    }
}

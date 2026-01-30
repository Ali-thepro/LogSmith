package com.logsmith.core.security;

import java.util.Collections;
import java.util.List;

// https://docs.oracle.com/en/java/javase/25/language/records.html#GUID-6699E26F-4A9B-4393-A08B-1E47D4B2D263
public record TenantContext(
        String tenantId,
        String tenantAlias,
        String userId,
        String email,
        List<TenantInfo> tenants
) {
    public TenantContext {
        tenants = tenants != null ? List.copyOf(tenants) : Collections.emptyList();
    }

    /**|
     * Backward-compatible constructor for single tenant scenarios.
     */
    public TenantContext(String tenantId, String tenantAlias, String userId, String email) {
        this(
                tenantId,
                tenantAlias,
                userId,
                email,
                tenantId != null && tenantAlias != null
                        ? List.of(new TenantInfo(tenantId, tenantAlias))
                        : Collections.emptyList()
        );
    }

    public static TenantContext empty() {
        return new TenantContext(null, null, null, null, Collections.emptyList());
    }

    // TODO: REMOVE THESE TWO NOT NEEDED, MAYBE hasMultipleTenants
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
}

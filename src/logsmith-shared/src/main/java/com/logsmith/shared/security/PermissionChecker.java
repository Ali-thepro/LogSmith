package com.logsmith.shared.security;

import org.springframework.stereotype.Component;

@Component("auth")
public class PermissionChecker {

    public boolean hasPermission(String permission) {
        return TenantContextHolder.hasPermission(permission);
    }

    public boolean hasAnyPermission(String... permissions) {
        return TenantContextHolder.getContext().hasAnyPermission(permissions);
    }

    public boolean hasAllPermissions(String... permissions) {
        return TenantContextHolder.getContext().hasAllPermissions(permissions);
    }

    public boolean isAdmin() {
        return TenantContextHolder.isAdmin();
    }
}

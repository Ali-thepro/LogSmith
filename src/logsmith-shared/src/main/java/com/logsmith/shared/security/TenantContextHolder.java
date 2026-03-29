package com.logsmith.shared.security;

import java.util.List;
import java.util.Set;

public final class TenantContextHolder {

    private static final ThreadLocal<TenantContext> contextHolder = new ThreadLocal<>();

    private TenantContextHolder() {
    }

    public static void setContext(TenantContext context) {
        contextHolder.set(context);
    }

    public static TenantContext getContext() {
        TenantContext context = contextHolder.get();
        return context != null ? context : TenantContext.empty();
    }

    public static void clear() {
        contextHolder.remove();
    }

    public static String getTenantId() {
        return getContext().tenantId();
    }

    public static String getUserId() {
        return getContext().userId();
    }

    public static String getEmail() {
        return getContext().email();
    }

    public static String getTenantAlias() {
        return getContext().tenantAlias();
    }

    public static List<TenantInfo> getAllTenants() {
        return getContext().tenants();
    }

    public static boolean hasMultipleTenants() {
        return getContext().hasMultipleTenants();
    }

    public static boolean belongsToTenant(String tenantId) {
        return getContext().belongsToTenant(tenantId);
    }

    public static List<String> getRoles() {
        return getContext().roles();
    }

    public static Set<String> getPermissions() {
        return getContext().permissions();
    }

    public static boolean hasPermission(String permission) {
        return getContext().hasPermission(permission);
    }

    public static boolean isAdmin() {
        return getContext().isAdmin();
    }
}

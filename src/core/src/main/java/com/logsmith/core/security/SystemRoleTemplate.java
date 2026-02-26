package com.logsmith.core.security;

import java.util.List;
import java.util.Set;

public enum SystemRoleTemplate {

    ADMIN(
            "ADMIN",
            "Full administrative access to all tenant resources",
            true,
            true,
            Set.of(
                    "tenant:read", "tenant:update", "tenant:delete", "tenant:invite", "tenant:remove_member",
                    "user:read", "user:update", "user:manage_roles",
                    "role:read", "role:create", "role:update", "role:delete",
                    "service:read", "service:create", "service:update", "service:delete",
                    "parser:read", "parser:create", "parser:update", "parser:delete",
                    "ingestion_key:read", "ingestion_key:create", "ingestion_key:revoke",
                    "log:read", "log:export",
                    "retrieval:read", "retrieval:restore",
                    "alert:read", "alert:create", "alert:update", "alert:delete", "alert:acknowledge"
            )
    ),

    OWNER(
            "OWNER",
            "Full access except tenant deletion",
            true,
            false,
            Set.of(
                    "tenant:read", "tenant:update", "tenant:invite", "tenant:remove_member",
                    "user:read", "user:update", "user:manage_roles",
                    "role:read", "role:create", "role:update", "role:delete",
                    "service:read", "service:create", "service:update", "service:delete",
                    "parser:read", "parser:create", "parser:update", "parser:delete",
                    "ingestion_key:read", "ingestion_key:create", "ingestion_key:revoke",
                    "log:read", "log:export",
                    "retrieval:read", "retrieval:restore",
                    "alert:read", "alert:create", "alert:update", "alert:delete", "alert:acknowledge"
            )
    ),

    MANAGER(
            "MANAGER",
            "Manages team members, services, parsers, keys, and alerts",
            true,
            false,
            Set.of(
                    "tenant:read", "tenant:invite", "tenant:remove_member",
                    "user:read", "user:update", "user:manage_roles",
                    "role:read",
                    "service:read", "service:create", "service:update", "service:delete",
                    "parser:read", "parser:create", "parser:update", "parser:delete",
                    "ingestion_key:read", "ingestion_key:create", "ingestion_key:revoke",
                    "log:read", "log:export",
                    "retrieval:read", "retrieval:restore",
                    "alert:read", "alert:create", "alert:update", "alert:delete", "alert:acknowledge"
            )
    ),

    DEVELOPER(
            "DEVELOPER",
            "View logs, can create and manage services, parsers, and ingestion keys",
            true,
            false,
            Set.of(
                    "service:read", "service:create", "service:update", "service:delete",
                    "parser:read", "parser:create", "parser:update", "parser:delete",
                    "ingestion_key:read", "ingestion_key:create", "ingestion_key:revoke",
                    "log:read", "log:export",
                    "alert:read", "alert:create", "alert:update", "alert:delete", "alert:acknowledge"
            )
    ),

    SRE(
            "SRE",
            "View logs and create alerts, can restore archived logs",
            true,
            false,
            Set.of(
                    "service:read",
                    "parser:read",
                    "ingestion_key:read",
                    "log:read", "log:export",
                    "retrieval:read", "retrieval:restore",
                    "alert:read", "alert:create", "alert:update", "alert:delete", "alert:acknowledge"
            )
    ),

    VIEWER(
            "VIEWER",
            "Read-only access to logs and alerts",
            true,
            false,
            Set.of(
                    "tenant:read", "role:read",
                    "service:read",
                    "log:read"
            )
    );

    private final String roleName;
    private final String description;
    private final boolean system;
    private final boolean immutable;
    private final Set<String> permissionNames;

    SystemRoleTemplate(String roleName, String description, boolean system,
                       boolean immutable, Set<String> permissionNames) {
        this.roleName = roleName;
        this.description = description;
        this.system = system;
        this.immutable = immutable;
        this.permissionNames = permissionNames;
    }

    public String getRoleName() {
        return roleName;
    }

    public String getDescription() {
        return description;
    }

    public boolean isSystem() {
        return system;
    }

    public boolean isImmutable() {
        return immutable;
    }

    public Set<String> getPermissionNames() {
        return permissionNames;
    }

    public static List<SystemRoleTemplate> all() {
        return List.of(values());
    }
}

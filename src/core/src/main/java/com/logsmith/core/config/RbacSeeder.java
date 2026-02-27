package com.logsmith.core.config;

import com.logsmith.core.entity.Permission;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.TenantRole;
import com.logsmith.core.repository.PermissionRepository;
import com.logsmith.core.repository.TenantRepository;
import com.logsmith.core.repository.TenantRoleRepository;
import com.logsmith.core.security.SystemRoleTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class RbacSeeder implements ApplicationRunner {

    private final PermissionRepository permissionRepository;
    private final TenantRepository tenantRepository;
    private final TenantRoleRepository tenantRoleRepository;

    private static final List<PermissionDefinition> PERMISSION_DEFINITIONS = List.of(
            // tenant
            new PermissionDefinition("tenant:read", "View tenant details", "tenant"),
            new PermissionDefinition("tenant:update", "Update tenant settings", "tenant"),
            new PermissionDefinition("tenant:delete", "Delete tenant", "tenant"),
            new PermissionDefinition("tenant:invite", "Invite users to tenant", "tenant"),
            new PermissionDefinition("tenant:remove_member", "Remove members from tenant", "tenant"),

            // user
            new PermissionDefinition("user:read", "View user profiles", "user"),
            new PermissionDefinition("user:update", "Update user profiles", "user"),
            new PermissionDefinition("user:manage_roles", "Assign and remove roles", "user"),

            // role
            new PermissionDefinition("role:read", "View roles and permissions", "role"),
            new PermissionDefinition("role:create", "Create custom roles", "role"),
            new PermissionDefinition("role:update", "Update role permissions", "role"),
            new PermissionDefinition("role:delete", "Delete custom roles", "role"),

            // service
            new PermissionDefinition("service:read", "View log services", "service"),
            new PermissionDefinition("service:create", "Create log services", "service"),
            new PermissionDefinition("service:update", "Update log services", "service"),
            new PermissionDefinition("service:delete", "Delete log services", "service"),

            // parser
            new PermissionDefinition("parser:read", "View parser profiles", "parser"),
            new PermissionDefinition("parser:create", "Create parser profiles", "parser"),
            new PermissionDefinition("parser:update", "Update parser profiles", "parser"),
            new PermissionDefinition("parser:delete", "Delete parser profiles", "parser"),

            // ingestion_key
            new PermissionDefinition("ingestion_key:read", "View ingestion keys", "ingestion_key"),
            new PermissionDefinition("ingestion_key:create", "Create ingestion keys", "ingestion_key"),
            new PermissionDefinition("ingestion_key:revoke", "Revoke ingestion keys", "ingestion_key"),

            // log
            new PermissionDefinition("log:read", "View logs", "log"),
            new PermissionDefinition("log:export", "Export logs", "log"),

            // retrieval
            new PermissionDefinition("retrieval:read", "View retrieval jobs", "retrieval"),
            new PermissionDefinition("retrieval:restore", "Restore archived logs", "retrieval"),

            // alert
            new PermissionDefinition("alert:read", "View alerts", "alert"),
            new PermissionDefinition("alert:create", "Create alert rules", "alert"),
            new PermissionDefinition("alert:update", "Update alert rules", "alert"),
            new PermissionDefinition("alert:delete", "Delete alert rules", "alert"),
            new PermissionDefinition("alert:acknowledge", "Acknowledge alerts", "alert")
    );

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int createdPermissions = seedPermissions();
        syncRolesForExistingTenants(createdPermissions > 0);
    }

    private int seedPermissions() {
        log.info("Seeding RBAC permissions...");

        int created = 0;
        for (PermissionDefinition def : PERMISSION_DEFINITIONS) {
            if (!permissionRepository.existsByName(def.name())) {
                Permission permission = Permission.builder()
                        .name(def.name())
                        .description(def.description())
                        .category(def.category())
                        .build();
                permissionRepository.save(permission);
                created++;
            }
        }

        log.info("RBAC permission seeding complete: {} new permissions created, {} total",
                created, PERMISSION_DEFINITIONS.size());
        return created;
    }

    private void syncRolesForExistingTenants(boolean newPermissionsAdded) {
        List<Tenant> allTenants = tenantRepository.findAll();
        if (allTenants.isEmpty()) {
            return;
        }

        log.info("Syncing system roles for {} existing tenant(s)...", allTenants.size());

        int rolesCreated = 0;
        int adminRolesUpdated = 0;

        for (Tenant tenant : allTenants) {
            for (SystemRoleTemplate template : SystemRoleTemplate.all()) {
                if (tenantRoleRepository.existsByTenantAndName(tenant, template.getRoleName())) {
                    // Role exists — sync ADMIN permissions if new permissions were added
                    if (newPermissionsAdded && template.isImmutable()) {
                        adminRolesUpdated += syncAdminPermissions(tenant, template);
                    }
                    continue;
                }

                // Role doesn't exist — create it with template permissions
                Set<Permission> permissions = new HashSet<>(
                        permissionRepository.findAllByNameIn(template.getPermissionNames())
                );

                TenantRole role = TenantRole.builder()
                        .tenant(tenant)
                        .name(template.getRoleName())
                        .description(template.getDescription())
                        .isSystem(template.isSystem())
                        .isImmutable(template.isImmutable())
                        .permissions(permissions)
                        .build();

                tenantRoleRepository.save(role);
                rolesCreated++;
                log.info("Created missing system role '{}' for tenant '{}'",
                        template.getRoleName(), tenant.getAlias());
            }
        }

        if (rolesCreated > 0 || adminRolesUpdated > 0) {
            log.info("Role sync complete: {} roles created, {} ADMIN roles updated across {} tenant(s)",
                    rolesCreated, adminRolesUpdated, allTenants.size());
        }
    }

    private int syncAdminPermissions(Tenant tenant, SystemRoleTemplate adminTemplate) {
        return tenantRoleRepository.findByTenantAndName(tenant, adminTemplate.getRoleName())
                .map(adminRole -> {
                    Set<Permission> allPermissions = new HashSet<>(permissionRepository.findAll());
                    if (!adminRole.getPermissions().equals(allPermissions)) {
                        adminRole.setPermissions(allPermissions);
                        tenantRoleRepository.save(adminRole);
                        log.info("Updated ADMIN permissions for tenant '{}' ({} permissions)",
                                tenant.getAlias(), allPermissions.size());
                        return 1;
                    }
                    return 0;
                })
                .orElse(0);
    }

    private record PermissionDefinition(String name, String description, String category) {
    }
}

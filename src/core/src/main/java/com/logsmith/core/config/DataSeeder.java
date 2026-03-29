package com.logsmith.core.config;

import com.logsmith.core.entity.*;
import com.logsmith.core.repository.*;
import com.logsmith.core.security.SystemRoleTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Value;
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
public class DataSeeder implements ApplicationRunner {

    private final PermissionRepository permissionRepository;
    private final TenantRepository tenantRepository;
    private final TenantRoleRepository tenantRoleRepository;
    private final UserRepository userRepository;
    private final UserTenantRoleRepository userTenantRoleRepository;
    private final com.logsmith.core.service.IsmPolicyService ismPolicyService;

    @Value("${logsmith.seed.dev-data:false}")
    private boolean devDataEnabled;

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

    private static final String DEV_TENANT_KEYCLOAK_ORG_ID = "8aea931f-5404-40a6-9a1b-bdf782cc07d3";
    private static final String DEV_TENANT_ALIAS = "acme";
    private static final String DEV_TENANT_NAME = "logsmith";
    private static final String DEV_TENANT_DOMAIN = "logsmith.com";

    private static final List<DevUserDefinition> DEV_USERS = List.of(
            new DevUserDefinition("62890947-5b70-40b6-b9b8-affa0c588d21",
                    "user@logsmith.com", "John Doe", "John", "Doe", "DEVELOPER"),
            new DevUserDefinition("885a744b-6d7c-4eb3-9ccc-d3dce5d466d6",
                    "admin@logsmith.com", "Admin Admin", "Admin", "Admin", "ADMIN")
    );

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

        log.info("RBAC permission seeding complete: {} new permissions created, {} total", created, PERMISSION_DEFINITIONS.size());
        return created;
    }

    @Override
    @Transactional
    public void run(@NonNull ApplicationArguments args) {
        int createdPermissions = seedPermissions();
        seedDevTenant();
        syncRolesForExistingTenants(createdPermissions > 0);
        seedDevUsers();
        seedIsmPolicies();
    }

    private void seedDevTenant() {
        if (!devDataEnabled) {
            return;
        }

        if (tenantRepository.existsByAlias(DEV_TENANT_ALIAS)) {
            log.info("Dev tenant '{}' already exists, skipping", DEV_TENANT_ALIAS);
            return;
        }

        log.info("Seeding dev tenant '{}'...", DEV_TENANT_ALIAS);

        Tenant tenant = Tenant.builder()
                .keycloakOrgId(DEV_TENANT_KEYCLOAK_ORG_ID)
                .name(DEV_TENANT_NAME)
                .alias(DEV_TENANT_ALIAS)
                .domains(List.of(DEV_TENANT_DOMAIN))
                .build();

        tenantRepository.save(tenant);
        log.info("Dev tenant '{}' created", DEV_TENANT_ALIAS);
    }

    private void seedDevUsers() {
        if (!devDataEnabled) {
            return;
        }

        Tenant tenant = tenantRepository.findByAlias(DEV_TENANT_ALIAS).orElse(null);
        if (tenant == null) {
            log.warn("Dev tenant '{}' not found, skipping dev user seeding", DEV_TENANT_ALIAS);
            return;
        }

        log.info("Seeding dev users...");

        for (DevUserDefinition def : DEV_USERS) {
            User user = userRepository.findByKeycloakId(def.keycloakId()).orElse(null);

            if (user == null) {
                user = User.builder()
                        .keycloakId(def.keycloakId())
                        .email(def.email())
                        .displayName(def.displayName())
                        .firstName(def.firstName())
                        .lastName(def.lastName())
                        .build();
                user = userRepository.save(user);
                log.info("Created dev user '{}'", def.email());
            }

            user.addTenant(tenant);
            user = userRepository.save(user);

            final User savedUser = user;
            tenantRoleRepository.findByTenantAndName(tenant, def.roleName()).ifPresent(role -> {
                if (!userTenantRoleRepository.existsByUserAndTenantAndTenantRole(savedUser, tenant, role)) {
                    UserTenantRole assignment = UserTenantRole.builder()
                            .user(savedUser)
                            .tenant(tenant)
                            .tenantRole(role)
                            .build();
                    userTenantRoleRepository.save(assignment);
                    log.info("Assigned role '{}' to user '{}'", def.roleName(), def.email());
                }
            });
        }

        log.info("Dev user seeding complete");
    }

    private void syncRolesForExistingTenants(boolean newPermissionsAdded) {
        boolean anyNewRoles = SystemRoleTemplate.all().stream()
                .anyMatch(template -> !tenantRoleRepository.existsByName(template.getRoleName()));

        if (!newPermissionsAdded && !anyNewRoles) {
            return;
        }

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
                    if (newPermissionsAdded && template.isImmutable()) {
                        adminRolesUpdated += syncAdminPermissions(tenant, template);
                    }
                    continue;
                }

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
                log.info("Created missing system role '{}' for tenant '{}'", template.getRoleName(), tenant.getAlias());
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
                        log.info("Updated ADMIN permissions for tenant '{}' ({} permissions)", tenant.getAlias(), allPermissions.size());
                        return 1;
                    }
                    return 0;
                })
                .orElse(0);
    }

    private void seedIsmPolicies() {
        List<Tenant> tenants = tenantRepository.findAll();
        for (Tenant tenant : tenants) {
            if (!ismPolicyService.policyExists(tenant.getId().toString())) {
                ismPolicyService.createPolicy(tenant);
            }
        }
    }

    private record PermissionDefinition(String name, String description, String category) {
    }

    private record DevUserDefinition(String keycloakId, String email, String displayName,
                                     String firstName, String lastName, String roleName) {
    }
}

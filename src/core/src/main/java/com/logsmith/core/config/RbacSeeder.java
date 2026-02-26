package com.logsmith.core.config;

import com.logsmith.core.entity.Permission;
import com.logsmith.core.repository.PermissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class RbacSeeder implements ApplicationRunner {

    private final PermissionRepository permissionRepository;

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
    }

    private record PermissionDefinition(String name, String description, String category) {
    }
}

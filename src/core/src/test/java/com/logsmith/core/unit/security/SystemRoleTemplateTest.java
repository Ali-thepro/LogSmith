package com.logsmith.core.unit.security;

import com.logsmith.core.security.SystemRoleTemplate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("SystemRoleTemplate Tests")
class SystemRoleTemplateTest {

    @Test
    @DisplayName("should define exactly 6 system role templates")
    void all_Returns6Templates() {
        assertThat(SystemRoleTemplate.all()).hasSize(6);
    }

    @Test
    @DisplayName("ADMIN should be immutable and system with all 32 permissions")
    void admin_IsImmutableAndHasAllPermissions() {
        SystemRoleTemplate admin = SystemRoleTemplate.ADMIN;

        assertThat(admin.isImmutable()).isTrue();
        assertThat(admin.isSystem()).isTrue();
        assertThat(admin.getPermissionNames()).hasSize(32);
    }

    @Test
    @DisplayName("OWNER should have all permissions except tenant:delete")
    void owner_ExcludesTenantDelete() {
        SystemRoleTemplate owner = SystemRoleTemplate.OWNER;

        assertThat(owner.isImmutable()).isFalse();
        assertThat(owner.isSystem()).isTrue();
        assertThat(owner.getPermissionNames()).doesNotContain("tenant:delete");
        assertThat(owner.getPermissionNames()).hasSize(31);
    }

    @Test
    @DisplayName("MANAGER should manage members, services, parsers, keys, alerts, and retrieval")
    void manager_HasExpectedPermissions() {
        SystemRoleTemplate manager = SystemRoleTemplate.MANAGER;

        assertThat(manager.isSystem()).isTrue();
        assertThat(manager.isImmutable()).isFalse();
        assertThat(manager.getPermissionNames()).hasSize(27);
        assertThat(manager.getPermissionNames()).contains(
                "tenant:invite", "tenant:remove_member",
                "user:read", "user:update", "user:manage_roles",
                "role:read"
        );
        assertThat(manager.getPermissionNames()).doesNotContain(
                "tenant:update", "tenant:delete",
                "role:create", "role:update", "role:delete"
        );
    }

    @Test
    @DisplayName("DEVELOPER should manage services, parsers, keys, and alerts but not users or tenant")
    void developer_HasExpectedPermissions() {
        SystemRoleTemplate developer = SystemRoleTemplate.DEVELOPER;

        assertThat(developer.isSystem()).isTrue();
        assertThat(developer.isImmutable()).isFalse();
        assertThat(developer.getPermissionNames()).hasSize(18);
        assertThat(developer.getPermissionNames()).contains(
                "service:read", "service:create", "service:update", "service:delete",
                "parser:read", "parser:create", "parser:update", "parser:delete",
                "ingestion_key:read", "ingestion_key:create", "ingestion_key:revoke",
                "log:read", "log:export",
                "alert:read", "alert:create", "alert:update", "alert:delete", "alert:acknowledge"
        );
        assertThat(developer.getPermissionNames()).noneMatch(p ->
                p.startsWith("tenant:") || p.startsWith("user:") || p.startsWith("role:") || p.startsWith("retrieval:"));
    }

    @Test
    @DisplayName("SRE should have log, alert, and retrieval access but read-only infrastructure")
    void sre_HasExpectedPermissions() {
        SystemRoleTemplate sre = SystemRoleTemplate.SRE;

        assertThat(sre.isSystem()).isTrue();
        assertThat(sre.isImmutable()).isFalse();
        assertThat(sre.getPermissionNames()).hasSize(12);
        assertThat(sre.getPermissionNames()).contains(
                "log:read", "log:export",
                "retrieval:read", "retrieval:restore",
                "alert:read", "alert:create", "alert:update", "alert:delete", "alert:acknowledge",
                "service:read", "parser:read", "ingestion_key:read"
        );
        assertThat(sre.getPermissionNames()).doesNotContain(
                "service:create", "service:update", "service:delete",
                "parser:create", "parser:update", "parser:delete"
        );
    }

    @Test
    @DisplayName("VIEWER should only have read permissions")
    void viewer_OnlyReadPermissions() {
        SystemRoleTemplate viewer = SystemRoleTemplate.VIEWER;

        assertThat(viewer.isSystem()).isTrue();
        assertThat(viewer.isImmutable()).isFalse();
        assertThat(viewer.getPermissionNames()).hasSize(4);
        assertThat(viewer.getPermissionNames())
                .containsExactlyInAnyOrder("tenant:read", "role:read", "service:read", "log:read");
        assertThat(viewer.getPermissionNames())
                .allMatch(perm -> perm.endsWith(":read"));
    }

    @Test
    @DisplayName("only ADMIN should be immutable")
    void onlyAdmin_IsImmutable() {
        List<SystemRoleTemplate> immutableTemplates = SystemRoleTemplate.all().stream()
                .filter(SystemRoleTemplate::isImmutable)
                .toList();

        assertThat(immutableTemplates).hasSize(1);
        assertThat(immutableTemplates.getFirst().getRoleName()).isEqualTo("ADMIN");
    }

    @Test
    @DisplayName("all templates should be system roles")
    void allTemplates_AreSystem() {
        assertThat(SystemRoleTemplate.all())
                .allMatch(SystemRoleTemplate::isSystem);
    }

    @Test
    @DisplayName("all permission names should follow category:action format")
    void allPermissions_FollowNamingConvention() {
        Set<String> allPerms = SystemRoleTemplate.ADMIN.getPermissionNames();

        assertThat(allPerms).allMatch(perm -> perm.contains(":") && perm.split(":").length == 2);
    }

    @Test
    @DisplayName("ADMIN permissions should be a superset of all other roles")
    void admin_IsSupersetOfAllRoles() {
        Set<String> adminPerms = SystemRoleTemplate.ADMIN.getPermissionNames();

        for (SystemRoleTemplate template : SystemRoleTemplate.all()) {
            assertThat(adminPerms).containsAll(template.getPermissionNames());
        }
    }
}

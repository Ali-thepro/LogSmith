package com.logsmith.core.unit.security;

import com.logsmith.shared.security.PermissionChecker;
import com.logsmith.shared.security.TenantContext;
import com.logsmith.shared.security.TenantContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("PermissionChecker Tests")
class PermissionCheckerTest {

    private final PermissionChecker checker = new PermissionChecker();

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    private void setContextWithPermissions(List<String> roles, Set<String> permissions) {
        TenantContext context = new TenantContext(
                "tenant-id", "tenant-alias", "user-id", "user@example.com",
                Collections.emptyList(), roles, permissions
        );
        TenantContextHolder.setContext(context);
    }

    @Nested
    @DisplayName("hasPermission()")
    class HasPermissionTests {

        @Test
        @DisplayName("should return true when user has the permission")
        void hasPermission_Present_ReturnsTrue() {
            setContextWithPermissions(List.of("DEVELOPER"), Set.of("log:read", "log:export"));

            assertThat(checker.hasPermission("log:read")).isTrue();
        }

        @Test
        @DisplayName("should return false when user lacks the permission")
        void hasPermission_Missing_ReturnsFalse() {
            setContextWithPermissions(List.of("VIEWER"), Set.of("log:read"));

            assertThat(checker.hasPermission("log:delete")).isFalse();
        }

        @Test
        @DisplayName("should return false when context has no permissions")
        void hasPermission_EmptyPermissions_ReturnsFalse() {
            setContextWithPermissions(List.of(), Set.of());

            assertThat(checker.hasPermission("log:read")).isFalse();
        }
    }

    @Nested
    @DisplayName("hasAnyPermission()")
    class HasAnyPermissionTests {

        @Test
        @DisplayName("should return true when at least one permission matches")
        void hasAnyPermission_OneMatches_ReturnsTrue() {
            setContextWithPermissions(List.of("SRE"), Set.of("log:read", "alert:read"));

            assertThat(checker.hasAnyPermission("log:delete", "log:read")).isTrue();
        }

        @Test
        @DisplayName("should return false when no permissions match")
        void hasAnyPermission_NoneMatch_ReturnsFalse() {
            setContextWithPermissions(List.of("VIEWER"), Set.of("log:read"));

            assertThat(checker.hasAnyPermission("tenant:delete", "user:manage_roles")).isFalse();
        }
    }

    @Nested
    @DisplayName("hasAllPermissions()")
    class HasAllPermissionsTests {

        @Test
        @DisplayName("should return true when all permissions are present")
        void hasAllPermissions_AllPresent_ReturnsTrue() {
            setContextWithPermissions(
                    List.of("ADMIN"),
                    Set.of("log:read", "log:export", "log:delete")
            );

            assertThat(checker.hasAllPermissions("log:read", "log:export")).isTrue();
        }

        @Test
        @DisplayName("should return false when one permission is missing")
        void hasAllPermissions_OneMissing_ReturnsFalse() {
            setContextWithPermissions(List.of("DEVELOPER"), Set.of("log:read"));

            assertThat(checker.hasAllPermissions("log:read", "log:delete")).isFalse();
        }
    }

    @Nested
    @DisplayName("isAdmin()")
    class IsAdminTests {

        @Test
        @DisplayName("should return true when user has ADMIN role")
        void isAdmin_HasAdminRole_ReturnsTrue() {
            setContextWithPermissions(List.of("ADMIN"), Set.of("log:read"));

            assertThat(checker.isAdmin()).isTrue();
        }

        @Test
        @DisplayName("should return false when user does not have ADMIN role")
        void isAdmin_NoAdminRole_ReturnsFalse() {
            setContextWithPermissions(List.of("VIEWER", "DEVELOPER"), Set.of("log:read"));

            assertThat(checker.isAdmin()).isFalse();
        }

        @Test
        @DisplayName("should return false when context is empty")
        void isAdmin_EmptyContext_ReturnsFalse() {
            TenantContextHolder.clear();

            assertThat(checker.isAdmin()).isFalse();
        }
    }
}

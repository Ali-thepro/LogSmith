package com.logsmith.core.unit.security;

import com.logsmith.core.security.TenantContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TenantContext RBAC Methods Tests")
class TenantContextRbacTest {

    @Nested
    @DisplayName("hasPermission()")
    class HasPermissionTests {

        @Test
        @DisplayName("should return true for present permission")
        void hasPermission_Present() {
            TenantContext ctx = new TenantContext(
                    "t1", "alias", "u1", "e@e.com",
                    Collections.emptyList(),
                    List.of("ADMIN"),
                    Set.of("log:read", "log:export")
            );

            assertThat(ctx.hasPermission("log:read")).isTrue();
        }

        @Test
        @DisplayName("should return false for absent permission")
        void hasPermission_Absent() {
            TenantContext ctx = new TenantContext(
                    "t1", "alias", "u1", "e@e.com",
                    Collections.emptyList(),
                    List.of("VIEWER"),
                    Set.of("log:read")
            );

            assertThat(ctx.hasPermission("log:delete")).isFalse();
        }
    }

    @Nested
    @DisplayName("hasAnyPermission()")
    class HasAnyPermissionTests {

        @Test
        @DisplayName("should return true when at least one matches")
        void hasAny_OneMatches() {
            TenantContext ctx = new TenantContext(
                    "t1", "alias", "u1", "e@e.com",
                    Collections.emptyList(), List.of(), Set.of("log:read")
            );

            assertThat(ctx.hasAnyPermission("log:read", "log:delete")).isTrue();
        }

        @Test
        @DisplayName("should return false when none match")
        void hasAny_NoneMatch() {
            TenantContext ctx = new TenantContext(
                    "t1", "alias", "u1", "e@e.com",
                    Collections.emptyList(), List.of(), Set.of("log:read")
            );

            assertThat(ctx.hasAnyPermission("tenant:delete", "user:update")).isFalse();
        }
    }

    @Nested
    @DisplayName("hasAllPermissions()")
    class HasAllPermissionsTests {

        @Test
        @DisplayName("should return true when all present")
        void hasAll_AllPresent() {
            TenantContext ctx = new TenantContext(
                    "t1", "alias", "u1", "e@e.com",
                    Collections.emptyList(), List.of(),
                    Set.of("log:read", "log:export", "log:delete")
            );

            assertThat(ctx.hasAllPermissions("log:read", "log:export")).isTrue();
        }

        @Test
        @DisplayName("should return false when one missing")
        void hasAll_OneMissing() {
            TenantContext ctx = new TenantContext(
                    "t1", "alias", "u1", "e@e.com",
                    Collections.emptyList(), List.of(), Set.of("log:read")
            );

            assertThat(ctx.hasAllPermissions("log:read", "log:delete")).isFalse();
        }
    }

    @Nested
    @DisplayName("isAdmin()")
    class IsAdminTests {

        @Test
        @DisplayName("should return true when ADMIN role present")
        void isAdmin_HasRole() {
            TenantContext ctx = new TenantContext(
                    "t1", "alias", "u1", "e@e.com",
                    Collections.emptyList(), List.of("ADMIN"), Set.of()
            );

            assertThat(ctx.isAdmin()).isTrue();
        }

        @Test
        @DisplayName("should return false when ADMIN role absent")
        void isAdmin_NoRole() {
            TenantContext ctx = new TenantContext(
                    "t1", "alias", "u1", "e@e.com",
                    Collections.emptyList(), List.of("VIEWER"), Set.of()
            );

            assertThat(ctx.isAdmin()).isFalse();
        }
    }

    @Nested
    @DisplayName("Backward-compatible constructors")
    class ConstructorTests {

        @Test
        @DisplayName("4-arg constructor should have empty roles and permissions")
        void fourArgConstructor_EmptyRbac() {
            TenantContext ctx = new TenantContext("t1", "alias", "u1", "e@e.com");

            assertThat(ctx.roles()).isEmpty();
            assertThat(ctx.permissions()).isEmpty();
        }

        @Test
        @DisplayName("5-arg constructor should have empty roles and permissions")
        void fiveArgConstructor_EmptyRbac() {
            TenantContext ctx = new TenantContext(
                    "t1", "alias", "u1", "e@e.com", Collections.emptyList()
            );

            assertThat(ctx.roles()).isEmpty();
            assertThat(ctx.permissions()).isEmpty();
        }

        @Test
        @DisplayName("empty() should return context with null fields and empty collections")
        void empty_ContextHasDefaults() {
            TenantContext ctx = TenantContext.empty();

            assertThat(ctx.tenantId()).isNull();
            assertThat(ctx.userId()).isNull();
            assertThat(ctx.roles()).isEmpty();
            assertThat(ctx.permissions()).isEmpty();
            assertThat(ctx.tenants()).isEmpty();
        }

        @Test
        @DisplayName("null roles and permissions should become empty collections")
        void nullRolesAndPermissions_BecomeEmpty() {
            TenantContext ctx = new TenantContext(
                    "t1", "alias", "u1", "e@e.com",
                    null, null, null
            );

            assertThat(ctx.roles()).isEmpty();
            assertThat(ctx.permissions()).isEmpty();
            assertThat(ctx.tenants()).isEmpty();
        }
    }
}

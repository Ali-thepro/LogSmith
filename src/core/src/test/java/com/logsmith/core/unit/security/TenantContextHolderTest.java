package com.logsmith.core.unit.security;

import com.logsmith.shared.security.TenantContext;
import com.logsmith.shared.security.TenantContextHolder;
import com.logsmith.shared.security.TenantInfo;
import org.junit.jupiter.api.*;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TenantContextHolder Tests")
class TenantContextHolderTest {

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    @Nested
    @DisplayName("setContext() and getContext()")
    class SetAndGetContextTests {

        @Test
        @DisplayName("should store and retrieve context")
        void setAndGetContext_Success() {
            // Given
            TenantContext context = new TenantContext("tenant-123", "tenant-alias", "user-456", "user@example.com", List.of(new TenantInfo("tenant-123", "tenant-alias")), Collections.emptyList(), Collections.emptySet());

            // When
            TenantContextHolder.setContext(context);
            TenantContext retrieved = TenantContextHolder.getContext();

            // Then
            assertThat(retrieved).isEqualTo(context);
            assertThat(retrieved.tenantId()).isEqualTo("tenant-123");
            assertThat(retrieved.tenantAlias()).isEqualTo("tenant-alias");
            assertThat(retrieved.userId()).isEqualTo("user-456");
            assertThat(retrieved.email()).isEqualTo("user@example.com");
        }

        @Test
        @DisplayName("should return empty context when not set")
        void getContext_NotSet_ReturnsEmpty() {
            // When
            TenantContext context = TenantContextHolder.getContext();

            // Then
            assertThat(context).isNotNull();
            assertThat(context.tenantId()).isNull();
            assertThat(context.tenantAlias()).isNull();
            assertThat(context.userId()).isNull();
            assertThat(context.email()).isNull();
            assertThat(context.isAuthenticated()).isFalse();
            assertThat(context.hasTenant()).isFalse();
        }

        @Test
        @DisplayName("should overwrite existing context")
        void setContext_Overwrite_Success() {
            // Given
            TenantContext first = new TenantContext("tenant-1", "alias-1", "user-1", "user1@example.com", List.of(new TenantInfo("tenant-1", "alias-1")), Collections.emptyList(), Collections.emptySet());
            TenantContext second = new TenantContext("tenant-2", "alias-2", "user-2", "user2@example.com", List.of(new TenantInfo("tenant-2", "alias-2")), Collections.emptyList(), Collections.emptySet());

            // When
            TenantContextHolder.setContext(first);
            TenantContextHolder.setContext(second);

            // Then
            TenantContext retrieved = TenantContextHolder.getContext();
            assertThat(retrieved).isEqualTo(second);
        }
    }

    @Nested
    @DisplayName("clear()")
    class ClearTests {

        @Test
        @DisplayName("should clear context")
        void clear_RemovesContext() {
            // Given
            TenantContext context = new TenantContext("tenant-123", "tenant-alias", "user-456", "user@example.com", List.of(new TenantInfo("tenant-123", "tenant-alias")), Collections.emptyList(), Collections.emptySet());
            TenantContextHolder.setContext(context);

            // When
            TenantContextHolder.clear();

            // Then
            TenantContext retrieved = TenantContextHolder.getContext();
            assertThat(retrieved.tenantId()).isNull();
            assertThat(retrieved.userId()).isNull();
        }

        @Test
        @DisplayName("should be safe to call when context not set")
        void clear_NotSet_NoException() {
            // When/Then - should not throw
            TenantContextHolder.clear();

            TenantContext context = TenantContextHolder.getContext();
            assertThat(context.tenantId()).isNull();
        }
    }

    @Nested
    @DisplayName("Convenience methods")
    class ConvenienceMethodTests {

        @BeforeEach
        void setUp() {
            TenantContext context = new TenantContext("tenant-123", "tenant-alias", "user-456", "user@example.com", List.of(new TenantInfo("tenant-123", "tenant-alias")), Collections.emptyList(), Collections.emptySet());
            TenantContextHolder.setContext(context);
        }

        @Test
        @DisplayName("getTenantId() should return tenant ID")
        void getTenantId_Success() {
            assertThat(TenantContextHolder.getTenantId()).isEqualTo("tenant-123");
        }

        @Test
        @DisplayName("getUserId() should return user ID")
        void getUserId_Success() {
            assertThat(TenantContextHolder.getUserId()).isEqualTo("user-456");
        }

        @Test
        @DisplayName("getEmail() should return email")
        void getEmail_Success() {
            assertThat(TenantContextHolder.getEmail()).isEqualTo("user@example.com");
        }

        @Test
        @DisplayName("getTenantAlias() should return tenant alias")
        void getTenantAlias_Success() {
            assertThat(TenantContextHolder.getTenantAlias()).isEqualTo("tenant-alias");
        }
    }

    @Nested
    @DisplayName("Thread isolation")
    class ThreadIsolationTests {

        @Test
        @DisplayName("should isolate context between threads")
        void threadIsolation_Success() throws Exception {
            // Given
            String mainThreadTenant = "main-tenant";
            String otherThreadTenant = "other-tenant";

            TenantContext mainContext = new TenantContext(mainThreadTenant, "main-alias", "main-user", "main@example.com", List.of(new TenantInfo(mainThreadTenant, "main-alias")), Collections.emptyList(), Collections.emptySet());
            TenantContextHolder.setContext(mainContext);

            AtomicReference<String> otherThreadResult = new AtomicReference<>();
            CountDownLatch latch = new CountDownLatch(1);

            // When
            Thread otherThread = new Thread(() -> {
                try {
                    TenantContext otherContext = new TenantContext(otherThreadTenant, "other-alias", "other-user", "other@example.com", List.of(new TenantInfo(otherThreadTenant, "other-alias")), Collections.emptyList(), Collections.emptySet());
                    TenantContextHolder.setContext(otherContext);
                    otherThreadResult.set(TenantContextHolder.getTenantId());
                } finally {
                    TenantContextHolder.clear();
                    latch.countDown();
                }
            });
            otherThread.start();
            latch.await();

            // Then
            assertThat(TenantContextHolder.getTenantId()).isEqualTo(mainThreadTenant);
            assertThat(otherThreadResult.get()).isEqualTo(otherThreadTenant);
        }

        @Test
        @DisplayName("should not leak context between threads")
        void threadIsolation_NoLeaks() throws Exception {
            // Given
            ExecutorService executor = Executors.newFixedThreadPool(2);
            CountDownLatch latch = new CountDownLatch(2);
            AtomicReference<String> thread1Result = new AtomicReference<>();
            AtomicReference<String> thread2Result = new AtomicReference<>();

            // When
            executor.submit(() -> {
                try {
                    TenantContextHolder.setContext(new TenantContext("tenant-1", "alias-1", "user-1", "user1@test.com", List.of(new TenantInfo("tenant-1", "alias-1")), Collections.emptyList(), Collections.emptySet()));
                    Thread.sleep(50); // Let other thread run
                    thread1Result.set(TenantContextHolder.getTenantId());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    TenantContextHolder.clear();
                    latch.countDown();
                }
            });

            executor.submit(() -> {
                try {
                    TenantContextHolder.setContext(new TenantContext("tenant-2", "alias-2", "user-2", "user2@test.com", List.of(new TenantInfo("tenant-2", "alias-2")), Collections.emptyList(), Collections.emptySet()));
                    Thread.sleep(50); // Let other thread run
                    thread2Result.set(TenantContextHolder.getTenantId());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    TenantContextHolder.clear();
                    latch.countDown();
                }
            });

            latch.await();
            executor.shutdown();

            // Then
            assertThat(thread1Result.get()).isEqualTo("tenant-1");
            assertThat(thread2Result.get()).isEqualTo("tenant-2");
        }
    }

    @Nested
    @DisplayName("Multi-tenant methods")
    class MultiTenantTests {

        @Test
        @DisplayName("getAllTenants() should return all tenants")
        void getAllTenants_Success() {
            // Given
            List<TenantInfo> tenants = List.of(
                    new TenantInfo("tenant-1", "alias-1"),
                    new TenantInfo("tenant-2", "alias-2")
            );
            TenantContext context = new TenantContext("tenant-1", "alias-1", "user-123", "user@example.com", tenants, Collections.emptyList(), Collections.emptySet());
            TenantContextHolder.setContext(context);

            // When
            List<TenantInfo> result = TenantContextHolder.getAllTenants();

            // Then
            assertThat(result).hasSize(2);
            assertThat(result).extracting(TenantInfo::tenantId).containsExactly("tenant-1", "tenant-2");
        }

        @Test
        @DisplayName("getAllTenants() should return empty list when no tenants")
        void getAllTenants_NoTenants_ReturnsEmptyList() {
            // Given - empty context
            TenantContextHolder.clear();

            // When
            List<TenantInfo> result = TenantContextHolder.getAllTenants();

            // Then
            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("hasMultipleTenants() should return true for multiple tenants")
        void hasMultipleTenants_MultipleTenants_ReturnsTrue() {
            // Given
            List<TenantInfo> tenants = List.of(
                    new TenantInfo("tenant-1", "alias-1"),
                    new TenantInfo("tenant-2", "alias-2")
            );
            TenantContext context = new TenantContext("tenant-1", "alias-1", "user-123", "user@example.com", tenants, Collections.emptyList(), Collections.emptySet());
            TenantContextHolder.setContext(context);

            // When/Then
            assertThat(TenantContextHolder.hasMultipleTenants()).isTrue();
        }

        @Test
        @DisplayName("hasMultipleTenants() should return false for single tenant")
        void hasMultipleTenants_SingleTenant_ReturnsFalse() {
            // Given
            TenantContext context = new TenantContext("tenant-1", "alias-1", "user-123", "user@example.com", Collections.emptyList(), Collections.emptyList(), Collections.emptySet());
            TenantContextHolder.setContext(context);

            // When/Then
            assertThat(TenantContextHolder.hasMultipleTenants()).isFalse();
        }


        @Test
        @DisplayName("belongsToTenant() should return true for user's tenant")
        void belongsToTenant_UserBelongs_ReturnsTrue() {
            // Given
            List<TenantInfo> tenants = List.of(
                    new TenantInfo("tenant-1", "alias-1"),
                    new TenantInfo("tenant-2", "alias-2")
            );
            TenantContext context = new TenantContext("tenant-1", "alias-1", "user-123", "user@example.com", tenants, Collections.emptyList(), Collections.emptySet());
            TenantContextHolder.setContext(context);

            // When/Then
            assertThat(TenantContextHolder.belongsToTenant("tenant-1")).isTrue();
            assertThat(TenantContextHolder.belongsToTenant("tenant-2")).isTrue();
        }

        @Test
        @DisplayName("belongsToTenant() should return false for non-member tenant")
        void belongsToTenant_UserDoesNotBelong_ReturnsFalse() {
            // Given
            List<TenantInfo> tenants = List.of(
                    new TenantInfo("tenant-1", "alias-1")
            );
            TenantContext context = new TenantContext("tenant-1", "alias-1", "user-123", "user@example.com", tenants, Collections.emptyList(), Collections.emptySet());
            TenantContextHolder.setContext(context);

            // When/Then
            assertThat(TenantContextHolder.belongsToTenant("other-tenant")).isFalse();
        }

        @Test
        @DisplayName("belongsToTenant() should return false when no context set")
        void belongsToTenant_EmptyContext_ReturnsFalse() {
            // Given
            TenantContextHolder.clear();

            // When/Then
            assertThat(TenantContextHolder.belongsToTenant("any-tenant")).isFalse();
        }

        @Test
        @DisplayName("hasMultipleTenants() should return false when no context set")
        void hasMultipleTenants_EmptyContext_ReturnsFalse() {
            // Given
            TenantContextHolder.clear();

            // When/Then
            assertThat(TenantContextHolder.hasMultipleTenants()).isFalse();
        }
    }

    @Nested
    @DisplayName("RBAC convenience methods")
    class RbacConvenienceMethodTests {

        @Test
        @DisplayName("getRoles() should return roles from context")
        void getRoles_ReturnsRolesFromContext() {
            // Given
            TenantContext context = new TenantContext(
                    "tenant-1", "alias-1", "user-123", "user@example.com",
                    List.of(new TenantInfo("tenant-1", "alias-1")),
                    List.of("ADMIN", "VIEWER"),
                    Set.of("tenant:read", "user:read")
            );
            TenantContextHolder.setContext(context);

            // When/Then
            assertThat(TenantContextHolder.getRoles()).containsExactlyInAnyOrder("ADMIN", "VIEWER");
        }

        @Test
        @DisplayName("getRoles() should return empty list when no context set")
        void getRoles_EmptyWhenNoContext() {
            // Given
            TenantContextHolder.clear();

            // When/Then
            assertThat(TenantContextHolder.getRoles()).isEmpty();
        }

        @Test
        @DisplayName("getPermissions() should return permissions from context")
        void getPermissions_ReturnsPermissionsFromContext() {
            // Given
            TenantContext context = new TenantContext(
                    "tenant-1", "alias-1", "user-123", "user@example.com",
                    List.of(new TenantInfo("tenant-1", "alias-1")),
                    List.of("VIEWER"),
                    Set.of("tenant:read", "user:read")
            );
            TenantContextHolder.setContext(context);

            // When/Then
            assertThat(TenantContextHolder.getPermissions()).containsExactlyInAnyOrder("tenant:read", "user:read");
        }

        @Test
        @DisplayName("getPermissions() should return empty set when no context set")
        void getPermissions_EmptyWhenNoContext() {
            // Given
            TenantContextHolder.clear();

            // When/Then
            assertThat(TenantContextHolder.getPermissions()).isEmpty();
        }

        @Test
        @DisplayName("hasPermission() should return true when permission is present")
        void hasPermission_WhenPresent_ReturnsTrue() {
            // Given
            TenantContext context = new TenantContext(
                    "tenant-1", "alias-1", "user-123", "user@example.com",
                    List.of(new TenantInfo("tenant-1", "alias-1")),
                    List.of("VIEWER"),
                    Set.of("tenant:read", "user:read")
            );
            TenantContextHolder.setContext(context);

            // When/Then
            assertThat(TenantContextHolder.hasPermission("tenant:read")).isTrue();
        }

        @Test
        @DisplayName("hasPermission() should return false when permission is absent")
        void hasPermission_WhenAbsent_ReturnsFalse() {
            // Given
            TenantContext context = new TenantContext(
                    "tenant-1", "alias-1", "user-123", "user@example.com",
                    List.of(new TenantInfo("tenant-1", "alias-1")),
                    List.of("VIEWER"),
                    Set.of("tenant:read", "user:read")
            );
            TenantContextHolder.setContext(context);

            // When/Then
            assertThat(TenantContextHolder.hasPermission("role:delete")).isFalse();
        }

        @Test
        @DisplayName("hasPermission() should return false when no context set")
        void hasPermission_WhenEmptyContext_ReturnsFalse() {
            // Given
            TenantContextHolder.clear();

            // When/Then
            assertThat(TenantContextHolder.hasPermission("anything")).isFalse();
        }

        @Test
        @DisplayName("isAdmin() should return true with ADMIN role")
        void isAdmin_WithAdminRole_ReturnsTrue() {
            // Given
            TenantContext context = new TenantContext(
                    "tenant-1", "alias-1", "user-123", "user@example.com",
                    List.of(new TenantInfo("tenant-1", "alias-1")),
                    List.of("ADMIN"),
                    Set.of("tenant:read")
            );
            TenantContextHolder.setContext(context);

            // When/Then
            assertThat(TenantContextHolder.isAdmin()).isTrue();
        }

        @Test
        @DisplayName("isAdmin() should return false without ADMIN role")
        void isAdmin_WithoutAdminRole_ReturnsFalse() {
            // Given
            TenantContext context = new TenantContext(
                    "tenant-1", "alias-1", "user-123", "user@example.com",
                    List.of(new TenantInfo("tenant-1", "alias-1")),
                    List.of("VIEWER"),
                    Set.of("tenant:read")
            );
            TenantContextHolder.setContext(context);

            // When/Then
            assertThat(TenantContextHolder.isAdmin()).isFalse();
        }

        @Test
        @DisplayName("isAdmin() should return false when no context set")
        void isAdmin_EmptyContext_ReturnsFalse() {
            // Given
            TenantContextHolder.clear();

            // When/Then
            assertThat(TenantContextHolder.isAdmin()).isFalse();
        }
    }
}

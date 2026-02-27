package com.logsmith.core.unit.config;

import com.logsmith.core.config.RbacSeeder;
import com.logsmith.core.entity.Permission;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.TenantRole;
import com.logsmith.core.repository.PermissionRepository;
import com.logsmith.core.repository.TenantRepository;
import com.logsmith.core.repository.TenantRoleRepository;
import com.logsmith.core.security.SystemRoleTemplate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.ApplicationArguments;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RbacSeeder Tests")
class RbacSeederTest {

    @Mock
    private PermissionRepository permissionRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private TenantRoleRepository tenantRoleRepository;

    @Mock
    private ApplicationArguments applicationArguments;

    @InjectMocks
    private RbacSeeder rbacSeeder;

    @Nested
    @DisplayName("Permission seeding")
    class PermissionSeedingTests {

        @Test
        @DisplayName("should seed all 32 permissions when database is empty")
        void run_EmptyDatabase_SeedsAllPermissions() {
            // Given
            when(permissionRepository.existsByName(anyString())).thenReturn(false);
            when(permissionRepository.save(any(Permission.class)))
                    .thenAnswer(inv -> inv.getArgument(0));
            when(tenantRepository.findAll()).thenReturn(Collections.emptyList());

            // When
            rbacSeeder.run(applicationArguments);

            // Then
            verify(permissionRepository, times(32)).save(any(Permission.class));
        }

        @Test
        @DisplayName("should skip existing permissions (idempotent)")
        void run_AllPermissionsExist_SkipsAll() {
            // Given
            when(permissionRepository.existsByName(anyString())).thenReturn(true);
            when(tenantRepository.findAll()).thenReturn(Collections.emptyList());

            // When
            rbacSeeder.run(applicationArguments);

            // Then
            verify(permissionRepository, never()).save(any(Permission.class));
        }

        @Test
        @DisplayName("should only create missing permissions")
        void run_SomeExist_CreatesOnlyMissing() {
            // Given - first call returns false (new), rest return true (existing)
            when(permissionRepository.existsByName(anyString()))
                    .thenReturn(false)  // first permission is new
                    .thenReturn(true);  // rest already exist
            when(permissionRepository.save(any(Permission.class)))
                    .thenAnswer(inv -> inv.getArgument(0));
            when(tenantRepository.findAll()).thenReturn(Collections.emptyList());

            // When
            rbacSeeder.run(applicationArguments);

            // Then
            verify(permissionRepository, times(1)).save(any(Permission.class));
        }

        @Test
        @DisplayName("should create permissions with correct categories")
        void run_CreatesPermissionsWithCorrectCategories() {
            // Given
            when(permissionRepository.existsByName(anyString())).thenReturn(false);
            when(permissionRepository.save(any(Permission.class)))
                    .thenAnswer(inv -> inv.getArgument(0));
            when(tenantRepository.findAll()).thenReturn(Collections.emptyList());

            // When
            rbacSeeder.run(applicationArguments);

            // Then
            ArgumentCaptor<Permission> captor = ArgumentCaptor.forClass(Permission.class);
            verify(permissionRepository, atLeastOnce()).save(captor.capture());

            var savedPermissions = captor.getAllValues();

            assertThat(savedPermissions)
                    .extracting(Permission::getName)
                    .contains("tenant:read", "user:read", "log:read", "alert:acknowledge");

            Permission tenantRead = savedPermissions.stream()
                    .filter(p -> "tenant:read".equals(p.getName()))
                    .findFirst()
                    .orElseThrow();
            assertThat(tenantRead.getCategory()).isEqualTo("tenant");
        }

        @Test
        @DisplayName("should seed permissions from all 9 categories")
        void run_CoversAllCategories() {
            // Given
            when(permissionRepository.existsByName(anyString())).thenReturn(false);
            when(permissionRepository.save(any(Permission.class)))
                    .thenAnswer(inv -> inv.getArgument(0));
            when(tenantRepository.findAll()).thenReturn(Collections.emptyList());

            // When
            rbacSeeder.run(applicationArguments);

            // Then
            ArgumentCaptor<Permission> captor = ArgumentCaptor.forClass(Permission.class);
            verify(permissionRepository, atLeastOnce()).save(captor.capture());

            var categories = captor.getAllValues().stream()
                    .map(Permission::getCategory)
                    .distinct()
                    .toList();

            assertThat(categories).containsExactlyInAnyOrder(
                    "tenant", "user", "role", "service", "parser",
                    "ingestion_key", "log", "retrieval", "alert"
            );
        }
    }

    @Nested
    @DisplayName("Role sync for existing tenants")
    class RoleSyncTests {

        @Test
        @DisplayName("should create missing system roles for existing tenants")
        void run_ExistingTenant_CreatesMissingRoles() {
            // Given - all permissions already exist
            when(permissionRepository.existsByName(anyString())).thenReturn(true);

            Tenant tenant = Tenant.builder().alias("acme").name("Acme Corp").build();
            when(tenantRepository.findAll()).thenReturn(List.of(tenant));

            // All roles exist except VIEWER
            when(tenantRoleRepository.existsByTenantAndName(eq(tenant), anyString()))
                    .thenReturn(true);
            when(tenantRoleRepository.existsByTenantAndName(tenant, "VIEWER"))
                    .thenReturn(false);
            when(permissionRepository.findAllByNameIn(any()))
                    .thenReturn(Collections.emptyList());
            when(tenantRoleRepository.save(any(TenantRole.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            rbacSeeder.run(applicationArguments);

            // Then - only VIEWER should be created
            ArgumentCaptor<TenantRole> captor = ArgumentCaptor.forClass(TenantRole.class);
            verify(tenantRoleRepository, times(1)).save(captor.capture());
            assertThat(captor.getValue().getName()).isEqualTo("VIEWER");
        }

        @Test
        @DisplayName("should sync ADMIN permissions when new permissions are added")
        void run_NewPermissions_SyncsAdminRole() {
            // Given - one new permission to trigger sync
            when(permissionRepository.existsByName(anyString())).thenReturn(true);
            when(permissionRepository.existsByName("alert:acknowledge")).thenReturn(false);
            when(permissionRepository.save(any(Permission.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            Tenant tenant = Tenant.builder().alias("acme").name("Acme Corp").build();
            when(tenantRepository.findAll()).thenReturn(List.of(tenant));

            // All roles exist
            when(tenantRoleRepository.existsByTenantAndName(eq(tenant), anyString()))
                    .thenReturn(true);

            // ADMIN role has outdated permissions
            Permission existingPerm = Permission.builder().name("tenant:read").build();
            TenantRole adminRole = TenantRole.builder()
                    .tenant(tenant)
                    .name("ADMIN")
                    .isImmutable(true)
                    .permissions(Set.of(existingPerm))
                    .build();
            when(tenantRoleRepository.findByTenantAndName(tenant, "ADMIN"))
                    .thenReturn(Optional.of(adminRole));

            Permission allPerm = Permission.builder().name("tenant:read").build();
            Permission newPerm = Permission.builder().name("alert:acknowledge").build();
            when(permissionRepository.findAll()).thenReturn(List.of(allPerm, newPerm));
            when(tenantRoleRepository.save(any(TenantRole.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            rbacSeeder.run(applicationArguments);

            // Then - ADMIN role should be saved with updated permissions
            ArgumentCaptor<TenantRole> captor = ArgumentCaptor.forClass(TenantRole.class);
            verify(tenantRoleRepository, atLeastOnce()).save(captor.capture());
            assertThat(captor.getValue().getName()).isEqualTo("ADMIN");
            assertThat(captor.getValue().getPermissions()).hasSize(2);
        }

        @Test
        @DisplayName("should not sync non-immutable roles when new permissions are added")
        void run_NewPermissions_DoesNotSyncNonImmutableRoles() {
            // Given - all permissions exist, no new ones
            when(permissionRepository.existsByName(anyString())).thenReturn(true);

            Tenant tenant = Tenant.builder().alias("acme").name("Acme Corp").build();
            when(tenantRepository.findAll()).thenReturn(List.of(tenant));

            // All roles exist
            when(tenantRoleRepository.existsByTenantAndName(eq(tenant), anyString()))
                    .thenReturn(true);

            // When
            rbacSeeder.run(applicationArguments);

            // Then - no roles should be created or updated
            verify(tenantRoleRepository, never()).save(any(TenantRole.class));
            verify(tenantRoleRepository, never()).findByTenantAndName(any(), anyString());
        }
    }
}

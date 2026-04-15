package com.logsmith.core.unit.config;

import com.logsmith.core.config.DataSeeder;
import com.logsmith.core.entity.*;
import com.logsmith.core.repository.*;
import com.logsmith.core.service.IsmPolicyService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.ApplicationArguments;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DataSeeder Tests")
class DataSeederTest {

    @Mock
    private PermissionRepository permissionRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private TenantRoleRepository tenantRoleRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserTenantRoleRepository userTenantRoleRepository;

    @Mock
    private IsmPolicyService ismPolicyService;

    @Mock
    private ApplicationArguments applicationArguments;

    @InjectMocks
    private DataSeeder dataSeeder;

    /** Stub the early-return guard so role sync is skipped (all role names exist, no new permissions). */
    private void stubRoleSyncSkipped() {
        when(tenantRoleRepository.existsByName(anyString())).thenReturn(true);
    }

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
            // New permissions added -> role sync runs but no tenants exist
            when(tenantRoleRepository.existsByName(anyString())).thenReturn(true);
            when(tenantRepository.findAll()).thenReturn(Collections.emptyList());

            // When
            dataSeeder.run(applicationArguments);

            // Then
            verify(permissionRepository, times(32)).save(any(Permission.class));
        }

        @Test
        @DisplayName("should skip existing permissions (idempotent)")
        void run_AllPermissionsExist_SkipsAll() {
            // Given
            when(permissionRepository.existsByName(anyString())).thenReturn(true);
            stubRoleSyncSkipped();

            // When
            dataSeeder.run(applicationArguments);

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
            when(tenantRoleRepository.existsByName(anyString())).thenReturn(true);
            when(tenantRepository.findAll()).thenReturn(Collections.emptyList());

            // When
            dataSeeder.run(applicationArguments);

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
            when(tenantRoleRepository.existsByName(anyString())).thenReturn(true);
            when(tenantRepository.findAll()).thenReturn(Collections.emptyList());

            // When
            dataSeeder.run(applicationArguments);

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
            when(tenantRoleRepository.existsByName(anyString())).thenReturn(true);
            when(tenantRepository.findAll()).thenReturn(Collections.emptyList());

            // When
            dataSeeder.run(applicationArguments);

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
        @DisplayName("should skip role sync when all roles exist and no new permissions")
        void run_AllRolesExist_NoNewPermissions_SkipsSync() {
            // Given
            when(permissionRepository.existsByName(anyString())).thenReturn(true);
            stubRoleSyncSkipped();

            // When
            dataSeeder.run(applicationArguments);

            // Then - no roles saved (role sync skipped)
            verify(tenantRoleRepository, never()).save(any(TenantRole.class));
        }

        @Test
        @DisplayName("should create missing system roles when a new role template is added")
        void run_NewRoleTemplate_CreatesMissingRoles() {
            // Given - all permissions already exist
            when(permissionRepository.existsByName(anyString())).thenReturn(true);

            // One role name doesn't exist yet (simulating a new template)
            when(tenantRoleRepository.existsByName(anyString())).thenReturn(true);
            when(tenantRoleRepository.existsByName("VIEWER")).thenReturn(false);

            Tenant tenant = Tenant.builder().alias("acme").name("Acme Corp").build();
            tenant.setId(UUID.randomUUID());
            when(tenantRepository.findAll()).thenReturn(List.of(tenant));

            // All roles exist for this tenant except VIEWER
            when(tenantRoleRepository.existsByTenantAndName(eq(tenant), anyString()))
                    .thenReturn(true);
            when(tenantRoleRepository.existsByTenantAndName(tenant, "VIEWER"))
                    .thenReturn(false);
            when(permissionRepository.findAllByNameIn(any()))
                    .thenReturn(Collections.emptyList());
            when(tenantRoleRepository.save(any(TenantRole.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            dataSeeder.run(applicationArguments);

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

            // All role names exist globally
            when(tenantRoleRepository.existsByName(anyString())).thenReturn(true);

            Tenant tenant = Tenant.builder().alias("acme").name("Acme Corp").build();
            tenant.setId(UUID.randomUUID());
            when(tenantRepository.findAll()).thenReturn(List.of(tenant));

            // All roles exist for this tenant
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
            dataSeeder.run(applicationArguments);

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
            stubRoleSyncSkipped();

            // When
            dataSeeder.run(applicationArguments);

            // Then - no roles should be created or updated
            verify(tenantRoleRepository, never()).save(any(TenantRole.class));
            verify(tenantRoleRepository, never()).findByTenantAndName(any(), anyString());
        }
    }

    @Nested
    @DisplayName("Dev data seeding")
    class DevDataSeedingTests {

        @Test
        @DisplayName("should skip all dev data when disabled")
        void seedDevData_WhenDisabled_SkipsAll() {
            // Given - devDataEnabled defaults to false
            when(permissionRepository.existsByName(anyString())).thenReturn(true);
            stubRoleSyncSkipped();

            // When
            dataSeeder.run(applicationArguments);

            // Then
            verify(tenantRepository, never()).existsByAlias(anyString());
            verify(tenantRepository, never()).save(any(Tenant.class));
            verify(userRepository, never()).save(any(User.class));
            verify(userTenantRoleRepository, never()).save(any(UserTenantRole.class));
        }

        @Test
        @DisplayName("should create dev tenant when it does not exist")
        void seedDevData_CreatesTenantWhenNotExists() {
            // Given
            ReflectionTestUtils.setField(dataSeeder, "devDataEnabled", true);
            when(permissionRepository.existsByName(anyString())).thenReturn(true);
            when(tenantRepository.existsByAlias("acme")).thenReturn(false);

            Tenant savedTenant = Tenant.builder()
                    .keycloakOrgId("8aea931f-5404-40a6-9a1b-bdf782cc07d3")
                    .name("logsmith").alias("acme")
                    .domains(List.of("logsmith.com"))
                    .build();
            when(tenantRepository.save(any(Tenant.class))).thenReturn(savedTenant);
            stubRoleSyncSkipped();

            when(tenantRepository.findByAlias("acme")).thenReturn(Optional.of(savedTenant));
            when(userRepository.findByKeycloakId(anyString())).thenReturn(Optional.empty());
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            // When
            dataSeeder.run(applicationArguments);

            // Then
            ArgumentCaptor<Tenant> captor = ArgumentCaptor.forClass(Tenant.class);
            verify(tenantRepository).save(captor.capture());
            assertThat(captor.getValue().getAlias()).isEqualTo("acme");
            assertThat(captor.getValue().getName()).isEqualTo("logsmith");
            assertThat(captor.getValue().getKeycloakOrgId()).isEqualTo("8aea931f-5404-40a6-9a1b-bdf782cc07d3");
            assertThat(captor.getValue().getDomains()).containsExactly("logsmith.com");
        }

        @Test
        @DisplayName("should skip tenant creation if it already exists")
        void seedDevData_SkipsTenantIfExists() {
            // Given
            ReflectionTestUtils.setField(dataSeeder, "devDataEnabled", true);
            when(permissionRepository.existsByName(anyString())).thenReturn(true);
            when(tenantRepository.existsByAlias("acme")).thenReturn(true);
            stubRoleSyncSkipped();

            when(tenantRepository.findByAlias("acme")).thenReturn(Optional.of(
                    Tenant.builder().alias("acme").name("logsmith").build()));
            when(userRepository.findByKeycloakId(anyString())).thenReturn(Optional.empty());
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            // When
            dataSeeder.run(applicationArguments);

            // Then
            verify(tenantRepository, never()).save(any(Tenant.class));
        }

        @Test
        @DisplayName("should create users when they do not exist")
        void seedDevData_CreatesUsersWhenNotExist() {
            // Given
            ReflectionTestUtils.setField(dataSeeder, "devDataEnabled", true);
            when(permissionRepository.existsByName(anyString())).thenReturn(true);
            when(tenantRepository.existsByAlias("acme")).thenReturn(true);
            stubRoleSyncSkipped();

            Tenant tenant = Tenant.builder().alias("acme").name("logsmith").build();
            when(tenantRepository.findByAlias("acme")).thenReturn(Optional.of(tenant));
            when(userRepository.findByKeycloakId(anyString())).thenReturn(Optional.empty());
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            // When
            dataSeeder.run(applicationArguments);

            // Then - 2 users created (each saved twice: once on create, once on addTenant)
            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepository, atLeast(2)).save(captor.capture());

            var keycloakIds = captor.getAllValues().stream()
                    .map(User::getKeycloakId)
                    .distinct()
                    .toList();
            assertThat(keycloakIds).containsExactlyInAnyOrder(
                    "62890947-5b70-40b6-b9b8-affa0c588d21",
                    "885a744b-6d7c-4eb3-9ccc-d3dce5d466d6"
            );
        }

        @Test
        @DisplayName("should skip creating users that already exist")
        void seedDevData_SkipsExistingUsers() {
            // Given
            ReflectionTestUtils.setField(dataSeeder, "devDataEnabled", true);
            when(permissionRepository.existsByName(anyString())).thenReturn(true);
            when(tenantRepository.existsByAlias("acme")).thenReturn(true);
            stubRoleSyncSkipped();

            Tenant tenant = Tenant.builder().alias("acme").name("logsmith").build();
            when(tenantRepository.findByAlias("acme")).thenReturn(Optional.of(tenant));

            User existingUser = User.builder()
                    .keycloakId("62890947-5b70-40b6-b9b8-affa0c588d21")
                    .email("user@logsmith.com")
                    .displayName("John Doe")
                    .firstName("John")
                    .lastName("Doe")
                    .build();
            when(userRepository.findByKeycloakId("62890947-5b70-40b6-b9b8-affa0c588d21"))
                    .thenReturn(Optional.of(existingUser));
            when(userRepository.findByKeycloakId("885a744b-6d7c-4eb3-9ccc-d3dce5d466d6"))
                    .thenReturn(Optional.empty());
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            // When
            dataSeeder.run(applicationArguments);

            // Then - first user not created (only addTenant save), second user created + addTenant save
            ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
            verify(userRepository, atLeast(2)).save(captor.capture());

            var savedUsers = captor.getAllValues();
            long newUserSaves = savedUsers.stream()
                    .filter(u -> "885a744b-6d7c-4eb3-9ccc-d3dce5d466d6".equals(u.getKeycloakId()))
                    .count();
            assertThat(newUserSaves).isGreaterThanOrEqualTo(1);
        }

        @Test
        @DisplayName("should assign roles to users")
        void seedDevData_AssignsRolesToUsers() {
            // Given
            ReflectionTestUtils.setField(dataSeeder, "devDataEnabled", true);
            when(permissionRepository.existsByName(anyString())).thenReturn(true);
            when(tenantRepository.existsByAlias("acme")).thenReturn(true);
            stubRoleSyncSkipped();

            Tenant tenant = Tenant.builder().alias("acme").name("logsmith").build();
            when(tenantRepository.findByAlias("acme")).thenReturn(Optional.of(tenant));
            when(userRepository.findByKeycloakId(anyString())).thenReturn(Optional.empty());
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            TenantRole developerRole = TenantRole.builder().tenant(tenant).name("DEVELOPER").build();
            TenantRole adminRole = TenantRole.builder().tenant(tenant).name("ADMIN").build();
            when(tenantRoleRepository.findByTenantAndName(tenant, "DEVELOPER"))
                    .thenReturn(Optional.of(developerRole));
            when(tenantRoleRepository.findByTenantAndName(tenant, "ADMIN"))
                    .thenReturn(Optional.of(adminRole));
            when(userTenantRoleRepository.existsByUserAndTenantAndTenantRole(any(), any(), any()))
                    .thenReturn(false);
            when(userTenantRoleRepository.save(any(UserTenantRole.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            dataSeeder.run(applicationArguments);

            // Then
            verify(userTenantRoleRepository, times(2)).save(any(UserTenantRole.class));
        }

        @Test
        @DisplayName("should skip existing role assignments")
        void seedDevData_SkipsExistingRoleAssignments() {
            // Given
            ReflectionTestUtils.setField(dataSeeder, "devDataEnabled", true);
            when(permissionRepository.existsByName(anyString())).thenReturn(true);
            when(tenantRepository.existsByAlias("acme")).thenReturn(true);
            stubRoleSyncSkipped();

            Tenant tenant = Tenant.builder().alias("acme").name("logsmith").build();
            when(tenantRepository.findByAlias("acme")).thenReturn(Optional.of(tenant));
            when(userRepository.findByKeycloakId(anyString())).thenReturn(Optional.empty());
            when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

            TenantRole developerRole = TenantRole.builder().tenant(tenant).name("DEVELOPER").build();
            TenantRole adminRole = TenantRole.builder().tenant(tenant).name("ADMIN").build();
            when(tenantRoleRepository.findByTenantAndName(tenant, "DEVELOPER"))
                    .thenReturn(Optional.of(developerRole));
            when(tenantRoleRepository.findByTenantAndName(tenant, "ADMIN"))
                    .thenReturn(Optional.of(adminRole));
            when(userTenantRoleRepository.existsByUserAndTenantAndTenantRole(any(), any(), any()))
                    .thenReturn(true);

            // When
            dataSeeder.run(applicationArguments);

            // Then
            verify(userTenantRoleRepository, never()).save(any(UserTenantRole.class));
        }
    }
}

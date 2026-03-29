package com.logsmith.core.unit.service;

import com.logsmith.core.dto.request.CreateRoleRequest;
import com.logsmith.core.dto.request.UpdateRoleRequest;
import com.logsmith.core.dto.response.PermissionResponse;
import com.logsmith.core.dto.response.RoleResponse;
import com.logsmith.core.dto.response.UserRolesResponse;
import com.logsmith.core.entity.Permission;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.TenantRole;
import com.logsmith.core.entity.User;
import com.logsmith.core.entity.UserTenantRole;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.PermissionRepository;
import com.logsmith.core.repository.TenantRoleRepository;
import com.logsmith.core.repository.UserRepository;
import com.logsmith.core.repository.UserTenantRoleRepository;
import com.logsmith.core.security.SystemRoleTemplate;
import com.logsmith.shared.security.TenantContext;
import com.logsmith.shared.security.TenantContextHolder;
import com.logsmith.core.service.RoleService;
import com.logsmith.core.unit.base.BaseUnitTest;
import com.logsmith.core.util.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@DisplayName("RoleService Tests")
class RoleServiceTest extends BaseUnitTest {

    @Mock
    private TenantRoleRepository tenantRoleRepository;

    @Mock
    private PermissionRepository permissionRepository;

    @Mock
    private UserTenantRoleRepository userTenantRoleRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private RoleService roleService;

    private Tenant tenant;
    private User user;

    @BeforeEach
    void setUp() {
        tenant = TestDataFactory.createTenant("test-org", "Test Org");
        user = TestDataFactory.createUser(DEFAULT_KEYCLOAK_USER_ID, DEFAULT_EMAIL);
    }

    @Nested
    @DisplayName("seedRolesForTenant()")
    class SeedRolesTests {

        @Test
        @DisplayName("should seed all system role templates for a new tenant")
        void seedRoles_NewTenant_SeedsAllRoles() {
            // Given
            when(tenantRoleRepository.existsByTenantAndName(any(Tenant.class), anyString()))
                    .thenReturn(false);
            when(permissionRepository.findAllByNameIn(any()))
                    .thenReturn(List.of(createPermission("log:read")));
            when(tenantRoleRepository.save(any(TenantRole.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            roleService.seedRolesForTenant(tenant);

            // Then
            verify(tenantRoleRepository, times(SystemRoleTemplate.all().size()))
                    .save(any(TenantRole.class));
        }

        @Test
        @DisplayName("should skip existing roles (idempotent)")
        void seedRoles_ExistingRoles_SkipsDuplicates() {
            // Given - all roles already exist
            when(tenantRoleRepository.existsByTenantAndName(any(Tenant.class), anyString()))
                    .thenReturn(true);

            // When
            roleService.seedRolesForTenant(tenant);

            // Then
            verify(tenantRoleRepository, never()).save(any(TenantRole.class));
        }

        @Test
        @DisplayName("should create ADMIN role as system and immutable")
        void seedRoles_AdminRole_IsSystemAndImmutable() {
            // Given
            when(tenantRoleRepository.existsByTenantAndName(any(Tenant.class), anyString()))
                    .thenReturn(false);
            when(permissionRepository.findAllByNameIn(any())).thenReturn(List.of());
            when(tenantRoleRepository.save(any(TenantRole.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            roleService.seedRolesForTenant(tenant);

            // Then
            ArgumentCaptor<TenantRole> captor = ArgumentCaptor.forClass(TenantRole.class);
            verify(tenantRoleRepository, atLeastOnce()).save(captor.capture());

            TenantRole adminRole = captor.getAllValues().stream()
                    .filter(r -> "ADMIN".equals(r.getName()))
                    .findFirst()
                    .orElseThrow();

            assertThat(adminRole.getIsSystem()).isTrue();
            assertThat(adminRole.getIsImmutable()).isTrue();
            assertThat(adminRole.getTenant()).isEqualTo(tenant);
        }
    }

    @Nested
    @DisplayName("getAllPermissions()")
    class GetAllPermissionsTests {

        @Test
        @DisplayName("should return all permissions")
        void getAllPermissions_ReturnsAll() {
            // Given
            Permission p1 = createPermission("log:read");
            Permission p2 = createPermission("log:export");
            when(permissionRepository.findAll()).thenReturn(List.of(p1, p2));

            // When
            List<PermissionResponse> result = roleService.getAllPermissions();

            // Then
            assertThat(result).hasSize(2);
            assertThat(result).extracting(PermissionResponse::getName)
                    .containsExactlyInAnyOrder("log:read", "log:export");
        }
    }

    @Nested
    @DisplayName("getRolesForTenant()")
    class GetRolesForTenantTests {

        @Test
        @DisplayName("should return all roles for tenant")
        void getRolesForTenant_ReturnsRoles() {
            // Given
            TenantRole role = createTenantRole("VIEWER", tenant);
            when(tenantRoleRepository.findByTenant(tenant)).thenReturn(List.of(role));

            // When
            List<RoleResponse> result = roleService.getRolesForTenant(tenant);

            // Then
            assertThat(result).hasSize(1);
            assertThat(result.getFirst().getName()).isEqualTo("VIEWER");
        }
    }

    @Nested
    @DisplayName("getRoleById()")
    class GetRoleByIdTests {

        @Test
        @DisplayName("should return role when found in correct tenant")
        void getRoleById_Success() {
            // Given
            TenantRole role = createTenantRole("EDITOR", tenant);
            when(tenantRoleRepository.findById(role.getId())).thenReturn(Optional.of(role));

            // When
            RoleResponse result = roleService.getRoleById(role.getId(), tenant);

            // Then
            assertThat(result.getName()).isEqualTo("EDITOR");
        }

        @Test
        @DisplayName("should throw ROLE_NOT_FOUND when role does not exist")
        void getRoleById_NotFound_Throws() {
            // Given
            UUID roleId = UUID.randomUUID();
            when(tenantRoleRepository.findById(roleId)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> roleService.getRoleById(roleId, tenant))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.ROLE_NOT_FOUND));
        }

        @Test
        @DisplayName("should throw ROLE_NOT_FOUND when role belongs to different tenant")
        void getRoleById_WrongTenant_Throws() {
            // Given
            Tenant otherTenant = TestDataFactory.createTenant("other-org", "Other Org");
            TenantRole role = createTenantRole("VIEWER", otherTenant);
            when(tenantRoleRepository.findById(role.getId())).thenReturn(Optional.of(role));

            // When/Then
            assertThatThrownBy(() -> roleService.getRoleById(role.getId(), tenant))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.ROLE_NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("createRole()")
    class CreateRoleTests {

        @Test
        @DisplayName("should create custom role with permissions")
        void createRole_Success() {
            // Given
            CreateRoleRequest request = CreateRoleRequest.builder()
                    .name("CUSTOM_ROLE")
                    .description("A custom role")
                    .permissionNames(List.of("log:read", "log:export"))
                    .build();

            Permission p1 = createPermission("log:read");
            Permission p2 = createPermission("log:export");

            when(tenantRoleRepository.existsByTenantAndName(tenant, "CUSTOM_ROLE")).thenReturn(false);
            when(permissionRepository.findAllByNameIn(List.of("log:read", "log:export")))
                    .thenReturn(List.of(p1, p2));
            when(tenantRoleRepository.save(any(TenantRole.class)))
                    .thenAnswer(inv -> {
                        TenantRole role = inv.getArgument(0);
                        setEntityId(role);
                        return role;
                    });

            // When
            RoleResponse result = roleService.createRole(request, tenant);

            // Then
            assertThat(result.getName()).isEqualTo("CUSTOM_ROLE");
            assertThat(result.getIsSystem()).isFalse();
            assertThat(result.getIsImmutable()).isFalse();
        }

        @Test
        @DisplayName("should throw when role name already exists")
        void createRole_DuplicateName_Throws() {
            // Given
            CreateRoleRequest request = CreateRoleRequest.builder()
                    .name("VIEWER")
                    .build();

            when(tenantRoleRepository.existsByTenantAndName(tenant, "VIEWER")).thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> roleService.createRole(request, tenant))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.VALIDATION_ERROR));
        }
    }

    @Nested
    @DisplayName("updateRole()")
    class UpdateRoleTests {

        @Test
        @DisplayName("should update role name and description")
        void updateRole_Success() {
            // Given
            TenantRole role = createTenantRole("CUSTOM", tenant);
            role.setIsImmutable(false);

            UpdateRoleRequest request = UpdateRoleRequest.builder()
                    .name("UPDATED_NAME")
                    .description("Updated description")
                    .build();

            when(tenantRoleRepository.findById(role.getId())).thenReturn(Optional.of(role));
            when(tenantRoleRepository.existsByTenantAndName(tenant, "UPDATED_NAME")).thenReturn(false);
            when(tenantRoleRepository.save(any(TenantRole.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            RoleResponse result = roleService.updateRole(role.getId(), request, tenant);

            // Then
            assertThat(result.getName()).isEqualTo("UPDATED_NAME");
        }

        @Test
        @DisplayName("should throw ROLE_IMMUTABLE when updating ADMIN role")
        void updateRole_ImmutableRole_Throws() {
            // Given
            TenantRole adminRole = createTenantRole("ADMIN", tenant);
            adminRole.setIsImmutable(true);

            UpdateRoleRequest request = UpdateRoleRequest.builder()
                    .name("NEW_NAME")
                    .build();

            when(tenantRoleRepository.findById(adminRole.getId())).thenReturn(Optional.of(adminRole));

            // When/Then
            assertThatThrownBy(() -> roleService.updateRole(adminRole.getId(), request, tenant))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.ROLE_IMMUTABLE));
        }

        @Test
        @DisplayName("should throw when renaming to existing name")
        void updateRole_DuplicateName_Throws() {
            // Given
            TenantRole role = createTenantRole("CUSTOM", tenant);

            UpdateRoleRequest request = UpdateRoleRequest.builder()
                    .name("VIEWER")
                    .build();

            when(tenantRoleRepository.findById(role.getId())).thenReturn(Optional.of(role));
            when(tenantRoleRepository.existsByTenantAndName(tenant, "VIEWER")).thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> roleService.updateRole(role.getId(), request, tenant))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.VALIDATION_ERROR));
        }
    }

    @Nested
    @DisplayName("setRolePermissions()")
    class SetRolePermissionsTests {

        @Test
        @DisplayName("should set permissions on a mutable role")
        void setRolePermissions_Success() {
            // Given
            TenantRole role = createTenantRole("CUSTOM", tenant);
            Permission perm = createPermission("log:read");

            when(tenantRoleRepository.findById(role.getId())).thenReturn(Optional.of(role));
            when(permissionRepository.findAllByNameIn(List.of("log:read"))).thenReturn(List.of(perm));
            when(tenantRoleRepository.save(any(TenantRole.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            RoleResponse result = roleService.setRolePermissions(role.getId(), List.of("log:read"), tenant);

            // Then
            assertThat(result).isNotNull();
            verify(tenantRoleRepository).save(any(TenantRole.class));
        }

        @Test
        @DisplayName("should throw ROLE_IMMUTABLE for ADMIN role")
        void setRolePermissions_ImmutableRole_Throws() {
            // Given
            TenantRole adminRole = createTenantRole("ADMIN", tenant);
            adminRole.setIsImmutable(true);

            when(tenantRoleRepository.findById(adminRole.getId())).thenReturn(Optional.of(adminRole));

            // When/Then
            assertThatThrownBy(() -> roleService.setRolePermissions(
                    adminRole.getId(), List.of("log:read"), tenant))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.ROLE_IMMUTABLE));
        }

        @Test
        @DisplayName("should throw when permission not found")
        void setRolePermissions_UnknownPermission_Throws() {
            // Given
            TenantRole role = createTenantRole("CUSTOM", tenant);

            when(tenantRoleRepository.findById(role.getId())).thenReturn(Optional.of(role));
            when(permissionRepository.findAllByNameIn(List.of("unknown:perm"))).thenReturn(List.of());

            // When/Then
            assertThatThrownBy(() -> roleService.setRolePermissions(
                    role.getId(), List.of("unknown:perm"), tenant))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.PERMISSION_NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("deleteRole()")
    class DeleteRoleTests {

        @Test
        @DisplayName("should delete a custom (non-system) role")
        void deleteRole_CustomRole_Success() {
            // Given
            TenantRole role = createTenantRole("CUSTOM", tenant);
            role.setIsSystem(false);

            when(tenantRoleRepository.findById(role.getId())).thenReturn(Optional.of(role));

            // When
            roleService.deleteRole(role.getId(), tenant);

            // Then
            verify(userTenantRoleRepository).deleteByTenantRole(role);
            verify(tenantRoleRepository).delete(role);
        }

        @Test
        @DisplayName("should throw ROLE_IS_SYSTEM for system roles")
        void deleteRole_SystemRole_Throws() {
            // Given
            TenantRole systemRole = createTenantRole("VIEWER", tenant);
            systemRole.setIsSystem(true);

            when(tenantRoleRepository.findById(systemRole.getId())).thenReturn(Optional.of(systemRole));

            // When/Then
            assertThatThrownBy(() -> roleService.deleteRole(systemRole.getId(), tenant))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.ROLE_IS_SYSTEM));

            verify(tenantRoleRepository, never()).delete(any());
        }

        @Test
        @DisplayName("should throw ROLE_NOT_FOUND when role does not exist")
        void deleteRole_NotFound_Throws() {
            // Given
            UUID roleId = UUID.randomUUID();
            when(tenantRoleRepository.findById(roleId)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> roleService.deleteRole(roleId, tenant))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.ROLE_NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("assignRoleToUser()")
    class AssignRoleTests {

        @Test
        @DisplayName("should assign role to user")
        void assignRole_Success() {
            // Given
            TenantRole role = createTenantRole("EDITOR", tenant);

            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
            when(tenantRoleRepository.findById(role.getId())).thenReturn(Optional.of(role));
            when(userTenantRoleRepository.existsByUserAndTenantAndTenantRole(user, tenant, role))
                    .thenReturn(false);
            when(userTenantRoleRepository.save(any(UserTenantRole.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            roleService.assignRoleToUser(user.getId(), role.getId(), tenant);

            // Then
            verify(userTenantRoleRepository).save(any(UserTenantRole.class));
        }

        @Test
        @DisplayName("should throw when user already has role")
        void assignRole_AlreadyAssigned_Throws() {
            // Given
            TenantRole role = createTenantRole("EDITOR", tenant);

            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
            when(tenantRoleRepository.findById(role.getId())).thenReturn(Optional.of(role));
            when(userTenantRoleRepository.existsByUserAndTenantAndTenantRole(user, tenant, role))
                    .thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> roleService.assignRoleToUser(user.getId(), role.getId(), tenant))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.VALIDATION_ERROR));
        }

        @Test
        @DisplayName("should throw FORBIDDEN when non-admin assigns ADMIN role")
        void assignRole_AdminByNonAdmin_ThrowsForbidden() {
            // Given
            TenantRole adminRole = createTenantRole("ADMIN", tenant);

            // Set context without ADMIN role
            TenantContext context = new TenantContext(
                    DEFAULT_KEYCLOAK_TENANT_ID, DEFAULT_TENANT_ALIAS,
                    DEFAULT_KEYCLOAK_USER_ID, DEFAULT_EMAIL,
                    Collections.emptyList(),
                    List.of("VIEWER"),  // not ADMIN
                    Set.of("role:read")
            );
            TenantContextHolder.setContext(context);

            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
            when(tenantRoleRepository.findById(adminRole.getId())).thenReturn(Optional.of(adminRole));

            // When/Then
            assertThatThrownBy(() -> roleService.assignRoleToUser(
                    user.getId(), adminRole.getId(), tenant))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.FORBIDDEN));
        }

        @Test
        @DisplayName("should allow ADMIN to assign ADMIN role")
        void assignRole_AdminByAdmin_Succeeds() {
            // Given
            TenantRole adminRole = createTenantRole("ADMIN", tenant);

            TenantContext context = new TenantContext(
                    DEFAULT_KEYCLOAK_TENANT_ID, DEFAULT_TENANT_ALIAS,
                    DEFAULT_KEYCLOAK_USER_ID, DEFAULT_EMAIL,
                    Collections.emptyList(),
                    List.of("ADMIN"),
                    Set.of("user:manage_roles")
            );
            TenantContextHolder.setContext(context);

            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
            when(tenantRoleRepository.findById(adminRole.getId())).thenReturn(Optional.of(adminRole));
            when(userTenantRoleRepository.existsByUserAndTenantAndTenantRole(user, tenant, adminRole))
                    .thenReturn(false);
            when(userTenantRoleRepository.save(any(UserTenantRole.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            roleService.assignRoleToUser(user.getId(), adminRole.getId(), tenant);

            // Then
            verify(userTenantRoleRepository).save(any(UserTenantRole.class));
        }
    }

    @Nested
    @DisplayName("removeRoleFromUser()")
    class RemoveRoleTests {

        @Test
        @DisplayName("should remove role when user has multiple roles")
        void removeRole_MultipleRoles_Success() {
            // Given
            TenantRole role = createTenantRole("EDITOR", tenant);

            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
            when(tenantRoleRepository.findById(role.getId())).thenReturn(Optional.of(role));
            when(userTenantRoleRepository.countByUserAndTenant(user, tenant)).thenReturn(2L);

            // When
            roleService.removeRoleFromUser(user.getId(), role.getId(), tenant);

            // Then
            verify(userTenantRoleRepository).deleteByUserAndTenantAndTenantRole(user, tenant, role);
        }

        @Test
        @DisplayName("should throw when removing last role")
        void removeRole_LastRole_Throws() {
            // Given
            TenantRole role = createTenantRole("VIEWER", tenant);

            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
            when(tenantRoleRepository.findById(role.getId())).thenReturn(Optional.of(role));
            when(userTenantRoleRepository.countByUserAndTenant(user, tenant)).thenReturn(1L);

            // When/Then
            assertThatThrownBy(() -> roleService.removeRoleFromUser(
                    user.getId(), role.getId(), tenant))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.VALIDATION_ERROR));

            verify(userTenantRoleRepository, never())
                    .deleteByUserAndTenantAndTenantRole(any(), any(), any());
        }
    }

    @Nested
    @DisplayName("getUserRoles()")
    class GetUserRolesTests {

        @Test
        @DisplayName("should return user roles with effective permissions")
        void getUserRoles_Success() {
            // Given
            TenantRole viewerRole = createTenantRole("VIEWER", tenant);
            Permission logRead = createPermission("log:read");
            viewerRole.setPermissions(Set.of(logRead));

            UserTenantRole assignment = UserTenantRole.builder()
                    .user(user)
                    .tenant(tenant)
                    .tenantRole(viewerRole)
                    .build();

            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
            when(userTenantRoleRepository.findByUserAndTenant(user, tenant))
                    .thenReturn(List.of(assignment));

            // When
            UserRolesResponse result = roleService.getUserRoles(user.getId(), tenant);

            // Then
            assertThat(result.getUserId()).isEqualTo(user.getId());
            assertThat(result.getRoles()).hasSize(1);
            assertThat(result.getRoles().getFirst().getName()).isEqualTo("VIEWER");
            assertThat(result.getEffectivePermissions()).contains("log:read");
        }
    }

    @Nested
    @DisplayName("getUserPermissionsForAllTenants()")
    class GetUserPermissionsForAllTenantsTests {

        @Test
        @DisplayName("should return permissions grouped by tenant")
        void getUserPermissions_MultipleTenants() {
            // Given
            String kcUserId = "kc-user-123";
            Tenant tenant1 = TestDataFactory.createTenant("kc-org-1", "org-1", "Org 1");
            Tenant tenant2 = TestDataFactory.createTenant("kc-org-2", "org-2", "Org 2");

            TenantRole adminRole = createTenantRole("ADMIN", tenant1);
            Permission perm1 = createPermission("log:read");
            adminRole.setPermissions(Set.of(perm1));

            TenantRole viewerRole = createTenantRole("VIEWER", tenant2);
            Permission perm2 = createPermission("tenant:read");
            viewerRole.setPermissions(Set.of(perm2));

            UserTenantRole utr1 = UserTenantRole.builder()
                    .user(user).tenant(tenant1).tenantRole(adminRole).build();
            UserTenantRole utr2 = UserTenantRole.builder()
                    .user(user).tenant(tenant2).tenantRole(viewerRole).build();

            when(userTenantRoleRepository.findByUserKeycloakIdWithPermissions(kcUserId))
                    .thenReturn(List.of(utr1, utr2));

            // When
            Map<String, Map<String, Object>> result =
                    roleService.getUserPermissionsForAllTenants(kcUserId);

            // Then
            assertThat(result).hasSize(2);
            assertThat(result).containsKey("kc-org-1");
            assertThat(result).containsKey("kc-org-2");

            @SuppressWarnings("unchecked")
            List<String> org1Roles = (List<String>) result.get("kc-org-1").get("roles");
            assertThat(org1Roles).contains("ADMIN");
        }

        @Test
        @DisplayName("should return empty map when user has no assignments")
        void getUserPermissions_NoAssignments_ReturnsEmpty() {
            // Given
            when(userTenantRoleRepository.findByUserKeycloakIdWithPermissions("kc-unknown"))
                    .thenReturn(List.of());

            // When
            Map<String, Map<String, Object>> result =
                    roleService.getUserPermissionsForAllTenants("kc-unknown");

            // Then
            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("assignDefaultRoleToUser()")
    class AssignDefaultRoleTests {

        @Test
        @DisplayName("should assign default role when it exists")
        void assignDefaultRole_Success() {
            // Given
            TenantRole viewerRole = createTenantRole("VIEWER", tenant);

            when(tenantRoleRepository.findByTenantAndName(tenant, "VIEWER"))
                    .thenReturn(Optional.of(viewerRole));
            when(userTenantRoleRepository.existsByUserAndTenantAndTenantRole(user, tenant, viewerRole))
                    .thenReturn(false);
            when(userTenantRoleRepository.save(any(UserTenantRole.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            roleService.assignDefaultRoleToUser(user, tenant, "VIEWER");

            // Then
            verify(userTenantRoleRepository).save(any(UserTenantRole.class));
        }

        @Test
        @DisplayName("should skip when role not found")
        void assignDefaultRole_RoleNotFound_Skips() {
            // Given
            when(tenantRoleRepository.findByTenantAndName(tenant, "NONEXISTENT"))
                    .thenReturn(Optional.empty());

            // When
            roleService.assignDefaultRoleToUser(user, tenant, "NONEXISTENT");

            // Then
            verify(userTenantRoleRepository, never()).save(any());
        }

        @Test
        @DisplayName("should skip when user already has role")
        void assignDefaultRole_AlreadyAssigned_Skips() {
            // Given
            TenantRole viewerRole = createTenantRole("VIEWER", tenant);

            when(tenantRoleRepository.findByTenantAndName(tenant, "VIEWER"))
                    .thenReturn(Optional.of(viewerRole));
            when(userTenantRoleRepository.existsByUserAndTenantAndTenantRole(user, tenant, viewerRole))
                    .thenReturn(true);

            // When
            roleService.assignDefaultRoleToUser(user, tenant, "VIEWER");

            // Then
            verify(userTenantRoleRepository, never()).save(any());
        }
    }

    // --- Helper methods ---

    private Permission createPermission(String name) {
        Permission permission = Permission.builder()
                .name(name)
                .description("Test permission " + name)
                .category(name.split(":")[0])
                .build();
        setEntityId(permission);
        return permission;
    }

    private TenantRole createTenantRole(String name, Tenant ownerTenant) {
        TenantRole role = TenantRole.builder()
                .tenant(ownerTenant)
                .name(name)
                .description("Test role " + name)
                .isSystem(true)
                .isImmutable(false)
                .permissions(new HashSet<>())
                .build();
        setEntityId(role);
        return role;
    }

    private void setEntityId(Object entity) {
        try {
            Class<?> clazz = entity.getClass();
            // BaseEntity fields
            var superclass = clazz.getSuperclass();
            var idField = superclass.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(entity, UUID.randomUUID());

            var createdAtField = superclass.getDeclaredField("createdAt");
            createdAtField.setAccessible(true);
            createdAtField.set(entity, Instant.now());

            var updatedAtField = superclass.getDeclaredField("updatedAt");
            updatedAtField.setAccessible(true);
            updatedAtField.set(entity, Instant.now());
        } catch (Exception e) {
            throw new RuntimeException("Failed to set entity fields", e);
        }
    }
}

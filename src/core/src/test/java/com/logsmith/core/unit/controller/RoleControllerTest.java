package com.logsmith.core.unit.controller;

import com.logsmith.core.config.SecurityConfig;
import com.logsmith.core.controller.RoleController;
import com.logsmith.core.dto.request.CreateRoleRequest;
import com.logsmith.core.dto.request.SetRolePermissionsRequest;
import com.logsmith.core.dto.request.UpdateRoleRequest;
import com.logsmith.core.dto.response.PermissionResponse;
import com.logsmith.core.dto.response.RoleResponse;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.exception.GlobalExceptionHandler;
import com.logsmith.core.service.RoleService;
import com.logsmith.core.service.TenantService;
import com.logsmith.core.unit.base.BaseControllerTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RoleController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("RoleController Tests")
class RoleControllerTest extends BaseControllerTest {

    @MockitoBean
    private RoleService roleService;

    @MockitoBean
    private TenantService tenantService;

    @MockitoBean
    private com.logsmith.core.repository.UserRepository userRepository;

    private Tenant tenant;

    @BeforeEach
    void setUp() {
        tenant = Tenant.builder()
                .name("Test Org")
                .alias("test-org")
                .build();
        when(tenantService.getCurrentTenantEntity()).thenReturn(tenant);
    }

    @Nested
    @DisplayName("GET /roles/permissions")
    class ListPermissionsTests {

        @Test
        @DisplayName("should return all permissions")
        void listPermissions_Success() throws Exception {
            // Given
            List<PermissionResponse> permissions = List.of(
                    PermissionResponse.builder()
                            .id(UUID.randomUUID())
                            .name("log:read")
                            .description("View logs")
                            .category("log")
                            .build(),
                    PermissionResponse.builder()
                            .id(UUID.randomUUID())
                            .name("log:export")
                            .description("Export logs")
                            .category("log")
                            .build()
            );

            when(roleService.getAllPermissions()).thenReturn(permissions);

            // When/Then
            mockMvc.perform(get("/roles/permissions"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$[0].name").value("log:read"))
                    .andExpect(jsonPath("$[1].name").value("log:export"));
        }
    }

    @Nested
    @DisplayName("GET /roles")
    class ListRolesTests {

        @Test
        @DisplayName("should return roles for current tenant")
        void listRoles_Success() throws Exception {
            // Given
            List<RoleResponse> roles = List.of(
                    RoleResponse.builder()
                            .id(UUID.randomUUID())
                            .name("ADMIN")
                            .isSystem(true)
                            .isImmutable(true)
                            .permissions(List.of())
                            .createdAt(Instant.now())
                            .updatedAt(Instant.now())
                            .build()
            );

            when(roleService.getRolesForTenant(tenant)).thenReturn(roles);

            // When/Then
            mockMvc.perform(get("/roles"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].name").value("ADMIN"))
                    .andExpect(jsonPath("$[0].isSystem").value(true));
        }
    }

    @Nested
    @DisplayName("GET /roles/{id}")
    class GetRoleTests {

        @Test
        @DisplayName("should return role by ID")
        void getRole_Success() throws Exception {
            // Given
            UUID roleId = UUID.randomUUID();
            RoleResponse response = RoleResponse.builder()
                    .id(roleId)
                    .name("EDITOR")
                    .description("Editor role")
                    .isSystem(true)
                    .isImmutable(false)
                    .permissions(List.of())
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();

            when(roleService.getRoleById(roleId, tenant)).thenReturn(response);

            // When/Then
            mockMvc.perform(get("/roles/{id}", roleId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("EDITOR"))
                    .andExpect(jsonPath("$.id").value(roleId.toString()));
        }

        @Test
        @DisplayName("should return 404 when role not found")
        void getRole_NotFound_Returns404() throws Exception {
            // Given
            UUID roleId = UUID.randomUUID();
            when(roleService.getRoleById(roleId, tenant))
                    .thenThrow(new ApiException(ErrorCode.ROLE_NOT_FOUND));

            // When/Then
            mockMvc.perform(get("/roles/{id}", roleId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ROLE_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("POST /roles")
    class CreateRoleTests {

        @Test
        @DisplayName("should create role and return 201")
        void createRole_Success() throws Exception {
            // Given
            CreateRoleRequest request = CreateRoleRequest.builder()
                    .name("CUSTOM_ROLE")
                    .description("A custom role")
                    .permissionNames(List.of("log:read"))
                    .build();

            RoleResponse response = RoleResponse.builder()
                    .id(UUID.randomUUID())
                    .name("CUSTOM_ROLE")
                    .description("A custom role")
                    .isSystem(false)
                    .isImmutable(false)
                    .permissions(List.of())
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();

            when(roleService.createRole(any(CreateRoleRequest.class), eq(tenant)))
                    .thenReturn(response);

            // When/Then
            mockMvc.perform(post("/roles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.name").value("CUSTOM_ROLE"))
                    .andExpect(jsonPath("$.isSystem").value(false));
        }

        @Test
        @DisplayName("should return 400 when name is blank")
        void createRole_BlankName_Returns400() throws Exception {
            // Given
            CreateRoleRequest request = CreateRoleRequest.builder()
                    .name("")
                    .build();

            // When/Then
            mockMvc.perform(post("/roles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("PUT /roles/{id}")
    class UpdateRoleTests {

        @Test
        @DisplayName("should update role successfully")
        void updateRole_Success() throws Exception {
            // Given
            UUID roleId = UUID.randomUUID();
            UpdateRoleRequest request = UpdateRoleRequest.builder()
                    .name("UPDATED_NAME")
                    .description("Updated description")
                    .build();

            RoleResponse response = RoleResponse.builder()
                    .id(roleId)
                    .name("UPDATED_NAME")
                    .description("Updated description")
                    .isSystem(false)
                    .isImmutable(false)
                    .permissions(List.of())
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();

            when(roleService.updateRole(eq(roleId), any(UpdateRoleRequest.class), eq(tenant)))
                    .thenReturn(response);

            // When/Then
            mockMvc.perform(put("/roles/{id}", roleId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("UPDATED_NAME"));
        }

        @Test
        @DisplayName("should return 403 when role is immutable")
        void updateRole_Immutable_Returns403() throws Exception {
            // Given
            UUID roleId = UUID.randomUUID();
            UpdateRoleRequest request = UpdateRoleRequest.builder()
                    .name("NEW_NAME")
                    .build();

            when(roleService.updateRole(eq(roleId), any(UpdateRoleRequest.class), eq(tenant)))
                    .thenThrow(new ApiException(ErrorCode.ROLE_IMMUTABLE));

            // When/Then
            mockMvc.perform(put("/roles/{id}", roleId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ROLE_IMMUTABLE"));
        }
    }

    @Nested
    @DisplayName("PUT /roles/{id}/permissions")
    class SetRolePermissionsTests {

        @Test
        @DisplayName("should set permissions successfully")
        void setPermissions_Success() throws Exception {
            // Given
            UUID roleId = UUID.randomUUID();
            SetRolePermissionsRequest request = SetRolePermissionsRequest.builder()
                    .permissionNames(List.of("log:read", "log:export"))
                    .build();

            RoleResponse response = RoleResponse.builder()
                    .id(roleId)
                    .name("CUSTOM")
                    .isSystem(false)
                    .isImmutable(false)
                    .permissions(List.of(
                            PermissionResponse.builder()
                                    .name("log:read")
                                    .build()
                    ))
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();

            when(roleService.setRolePermissions(eq(roleId), eq(List.of("log:read", "log:export")), eq(tenant)))
                    .thenReturn(response);

            // When/Then
            mockMvc.perform(put("/roles/{id}/permissions", roleId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("CUSTOM"));
        }
    }

    @Nested
    @DisplayName("DELETE /roles/{id}")
    class DeleteRoleTests {

        @Test
        @DisplayName("should delete role and return 204")
        void deleteRole_Success() throws Exception {
            // Given
            UUID roleId = UUID.randomUUID();
            doNothing().when(roleService).deleteRole(roleId, tenant);

            // When/Then
            mockMvc.perform(delete("/roles/{id}", roleId))
                    .andExpect(status().isNoContent());

            verify(roleService).deleteRole(roleId, tenant);
        }

        @Test
        @DisplayName("should return 403 when deleting system role")
        void deleteRole_SystemRole_Returns403() throws Exception {
            // Given
            UUID roleId = UUID.randomUUID();
            doThrow(new ApiException(ErrorCode.ROLE_IS_SYSTEM))
                    .when(roleService).deleteRole(roleId, tenant);

            // When/Then
            mockMvc.perform(delete("/roles/{id}", roleId))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ROLE_IS_SYSTEM"));
        }

        @Test
        @DisplayName("should return 404 when role not found")
        void deleteRole_NotFound_Returns404() throws Exception {
            // Given
            UUID roleId = UUID.randomUUID();
            doThrow(new ApiException(ErrorCode.ROLE_NOT_FOUND))
                    .when(roleService).deleteRole(roleId, tenant);

            // When/Then
            mockMvc.perform(delete("/roles/{id}", roleId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ROLE_NOT_FOUND"));
        }
    }
}

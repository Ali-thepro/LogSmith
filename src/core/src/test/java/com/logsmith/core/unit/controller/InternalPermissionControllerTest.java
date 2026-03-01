package com.logsmith.core.unit.controller;

import com.logsmith.core.config.SecurityConfig;
import com.logsmith.core.controller.internal.InternalPermissionController;
import com.logsmith.core.exception.GlobalExceptionHandler;
import com.logsmith.core.service.RoleService;
import com.logsmith.core.unit.base.BaseControllerTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(InternalPermissionController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("InternalPermissionController Tests")
class InternalPermissionControllerTest extends BaseControllerTest {

    @MockitoBean
    private RoleService roleService;

    @MockitoBean
    private com.logsmith.core.repository.UserRepository userRepository;

    @Nested
    @DisplayName("GET /internal/users/{keycloakUserId}/permissions")
    class GetUserPermissionsTests {

        @Test
        @DisplayName("should return permissions for user across all tenants")
        void getUserPermissions_Success() throws Exception {
            // Given
            String keycloakUserId = "kc-user-123";

            Map<String, Object> org1Perms = Map.of(
                    "roles", List.of("ADMIN"),
                    "permissions", List.of("log:read", "log:export", "tenant:read")
            );
            Map<String, Object> org2Perms = Map.of(
                    "roles", List.of("VIEWER"),
                    "permissions", List.of("log:read")
            );

            Map<String, Map<String, Object>> result = Map.of(
                    "org-uuid-1", org1Perms,
                    "org-uuid-2", org2Perms
            );

            when(roleService.getUserPermissionsForAllTenants(keycloakUserId)).thenReturn(result);

            // When/Then
            mockMvc.perform(get("/internal/users/{keycloakUserId}/permissions", keycloakUserId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.org-uuid-1.roles[0]").value("ADMIN"))
                    .andExpect(jsonPath("$.org-uuid-2.roles[0]").value("VIEWER"));
        }

        @Test
        @DisplayName("should return empty map when user has no tenants")
        void getUserPermissions_NoTenants_ReturnsEmpty() throws Exception {
            // Given
            String keycloakUserId = "kc-unknown";
            when(roleService.getUserPermissionsForAllTenants(keycloakUserId))
                    .thenReturn(Map.of());

            // When/Then
            mockMvc.perform(get("/internal/users/{keycloakUserId}/permissions", keycloakUserId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isEmpty());
        }
    }
}

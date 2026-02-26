package com.logsmith.core.unit.controller;

import com.logsmith.core.config.SecurityConfig;
import com.logsmith.core.controller.UserController;
import com.logsmith.core.dto.request.UpdateUserRequest;
import com.logsmith.core.dto.response.TenantResponse;
import com.logsmith.core.dto.response.UserResponse;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.exception.GlobalExceptionHandler;
import com.logsmith.core.service.UserService;
import com.logsmith.core.service.TenantService;
import com.logsmith.core.service.RoleService;
import com.logsmith.core.repository.UserRepository;
import com.logsmith.core.unit.base.BaseControllerTest;
import com.logsmith.core.util.TestDataFactory;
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

@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("UserController Tests")
class UserControllerTest extends BaseControllerTest {

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private RoleService roleService;

    @MockitoBean
    private TenantService tenantService;

    @MockitoBean
    private UserRepository userRepository;

    @Nested
    @DisplayName("GET /users/me")
    class GetCurrentUserTests {

        @Test
        @DisplayName("should return current user")
        void getCurrentUser_Success() throws Exception {
            // Given
            UserResponse response = UserResponse.builder()
                    .id(UUID.randomUUID())
                    .email("user@example.com")
                    .firstName("Test")
                    .lastName("User")
                    .displayName("Test User")
                    .isActive(true)
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .tenants(List.of())
                    .build();

            when(userService.getCurrentUser()).thenReturn(response);

            // When/Then
            mockMvc.perform(get("/users/me"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.email").value("user@example.com"))
                    .andExpect(jsonPath("$.displayName").value("Test User"));
        }

        @Test
        @DisplayName("should return 401 when unauthorized")
        void getCurrentUser_Unauthorized_Returns401() throws Exception {
            // Given
            when(userService.getCurrentUser())
                    .thenThrow(new ApiException(ErrorCode.UNAUTHORIZED));

            // When/Then
            mockMvc.perform(get("/users/me"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
    }

    @Nested
    @DisplayName("GET /users/me/tenants")
    class GetCurrentUserTenantsTests {

        @Test
        @DisplayName("should return current user tenants")
        void getCurrentUserTenants_Success() throws Exception {
            // Given
            List<TenantResponse> orgs = List.of(
                    TenantResponse.builder()
                            .id(UUID.randomUUID())
                            .name("Test Org")
                            .alias("test-org")
                            .build()
            );

            when(userService.getCurrentUserTenants()).thenReturn(orgs);

            // When/Then
            mockMvc.perform(get("/users/me/tenants"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].name").value("Test Org"))
                    .andExpect(jsonPath("$[0].alias").value("test-org"));
        }
    }

    @Nested
    @DisplayName("GET /users")
    class GetUsersInTenantTests {

        @Test
        @DisplayName("should return users in tenant")
        void getUsersInTenant_Success() throws Exception {
            // Given
            List<UserResponse> users = List.of(
                    UserResponse.builder()
                            .id(UUID.randomUUID())
                            .email("user1@example.com")
                            .tenants(List.of())
                            .build(),
                    UserResponse.builder()
                            .id(UUID.randomUUID())
                            .email("user2@example.com")
                            .tenants(List.of())
                            .build()
            );

            when(userService.getUsersInCurrentTenant()).thenReturn(users);

            // When/Then
            mockMvc.perform(get("/users"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$[0].email").value("user1@example.com"))
                    .andExpect(jsonPath("$[1].email").value("user2@example.com"));
        }

        @Test
        @DisplayName("should return 404 when tenant not found")
        void getUsersInTenant_TenantNotFound_Returns404() throws Exception {
            // Given
            when(userService.getUsersInCurrentTenant())
                    .thenThrow(new ApiException(ErrorCode.TENANT_NOT_FOUND));

            // When/Then
            mockMvc.perform(get("/users"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("TENANT_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("GET /users/{id}")
    class GetUserByIdTests {

        @Test
        @DisplayName("should return user by id")
        void getUserById_Success() throws Exception {
            // Given
            UUID userId = UUID.randomUUID();
            UserResponse response = UserResponse.builder()
                    .id(userId)
                    .email("user@example.com")
                    .tenants(List.of())
                    .build();

            when(userService.getUserById(userId)).thenReturn(response);

            // When/Then
            mockMvc.perform(get("/users/{id}", userId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(userId.toString()))
                    .andExpect(jsonPath("$.email").value("user@example.com"));
        }

        @Test
        @DisplayName("should return 404 when user not found")
        void getUserById_NotFound_Returns404() throws Exception {
            // Given
            UUID userId = UUID.randomUUID();
            when(userService.getUserById(userId))
                    .thenThrow(new ApiException(ErrorCode.USER_NOT_FOUND));

            // When/Then
            mockMvc.perform(get("/users/{id}", userId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        }

        @Test
        @DisplayName("should return 403 when forbidden")
        void getUserById_Forbidden_Returns403() throws Exception {
            // Given
            UUID userId = UUID.randomUUID();
            when(userService.getUserById(userId))
                    .thenThrow(new ApiException(ErrorCode.FORBIDDEN));

            // When/Then
            mockMvc.perform(get("/users/{id}", userId))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }
    }

    @Nested
    @DisplayName("PUT /users/{id}")
    class UpdateUserTests {

        @Test
        @DisplayName("should update user successfully")
        void updateUser_Success() throws Exception {
            // Given
            UUID userId = UUID.randomUUID();
            UpdateUserRequest request = TestDataFactory.createUpdateUserRequest();
            UserResponse response = UserResponse.builder()
                    .id(userId)
                    .email("user@example.com")
                    .firstName(request.getFirstName())
                    .lastName(request.getLastName())
                    .tenants(List.of())
                    .build();

            when(userService.updateUser(eq(userId), any(UpdateUserRequest.class))).thenReturn(response);

            // When/Then
            mockMvc.perform(put("/users/{id}", userId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.firstName").value(request.getFirstName()));
        }


        @Test
        @DisplayName("should return 403 when updating another user")
        void updateUser_AnotherUser_Returns403() throws Exception {
            // Given
            UUID userId = UUID.randomUUID();
            UpdateUserRequest request = TestDataFactory.createUpdateUserRequest();

            when(userService.updateUser(eq(userId), any(UpdateUserRequest.class)))
                    .thenThrow(new ApiException(ErrorCode.FORBIDDEN, "Cannot update another user"));

            // When/Then
            mockMvc.perform(put("/users/{id}", userId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }
    }

    @Nested
    @DisplayName("GET /users/{id}/tenants")
    class GetUserTenantsTests {

        @Test
        @DisplayName("should return user tenants")
        void getUserTenants_Success() throws Exception {
            // Given
            UUID userId = UUID.randomUUID();
            List<TenantResponse> orgs = List.of(
                    TenantResponse.builder()
                            .id(UUID.randomUUID())
                            .name("Test Org")
                            .alias("test-org")
                            .build()
            );

            when(userService.getUserTenants(userId)).thenReturn(orgs);

            // When/Then
            mockMvc.perform(get("/users/{id}/tenants", userId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].name").value("Test Org"));
        }

        @Test
        @DisplayName("should return 403 when accessing another user's tenants")
        void getUserTenants_Forbidden_Returns403() throws Exception {
            // Given
            UUID userId = UUID.randomUUID();
            when(userService.getUserTenants(userId))
                    .thenThrow(new ApiException(ErrorCode.FORBIDDEN));

            // When/Then
            mockMvc.perform(get("/users/{id}/tenants", userId))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }
    }
}

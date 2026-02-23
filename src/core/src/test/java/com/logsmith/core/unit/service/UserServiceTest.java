package com.logsmith.core.unit.service;

import com.logsmith.core.dto.request.UpdateUserRequest;
import com.logsmith.core.dto.response.TenantResponse;
import com.logsmith.core.dto.response.UserResponse;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.User;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.TenantRepository;
import com.logsmith.core.repository.UserRepository;
import com.logsmith.core.service.UserService;
import com.logsmith.core.service.keycloak.KeycloakUserService;
import com.logsmith.core.unit.base.BaseUnitTest;
import com.logsmith.core.util.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("UserService Tests")
class UserServiceTest extends BaseUnitTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private KeycloakUserService keycloakUserService;

    @InjectMocks
    private UserService userService;

    private User testUser;
    private Tenant testTenant;

    @BeforeEach
    void setUp() {
        testTenant = TestDataFactory.createTenant(DEFAULT_KEYCLOAK_TENANT_ID, "test-tenant", "Test Tenant");
        testUser = TestDataFactory.createUser(DEFAULT_KEYCLOAK_USER_ID, DEFAULT_EMAIL);
        testUser.addTenant(testTenant);
    }

    @Nested
    @DisplayName("getCurrentUser()")
    class GetCurrentUserTests {

        @Test
        @DisplayName("should return current user successfully")
        void getCurrentUser_Success() {
            // Given
            when(userRepository.findByKeycloakId(DEFAULT_KEYCLOAK_USER_ID))
                    .thenReturn(Optional.of(testUser));

            // When
            UserResponse response = userService.getCurrentUser();

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getEmail()).isEqualTo(testUser.getEmail());
        }

        @Test
        @DisplayName("should throw unauthorized when no context")
        void getCurrentUser_NoContext_ThrowsUnauthorized() {
            // Given
            clearContext();

            // When/Then
            assertThatThrownBy(() -> userService.getCurrentUser())
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                    });
        }

        @Test
        @DisplayName("should throw not found when user not in database")
        void getCurrentUser_NotFound_ThrowsNotFound() {
            // Given
            when(userRepository.findByKeycloakId(DEFAULT_KEYCLOAK_USER_ID))
                    .thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> userService.getCurrentUser())
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND);
                    });
        }
    }

    @Nested
    @DisplayName("getUserById()")
    class GetUserByIdTests {

        @Test
        @DisplayName("should return user when in same tenant")
        void getUserById_Success() {
            // Given
            UUID userId = testUser.getId();
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            // When
            UserResponse response = userService.getUserById(userId);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(userId);
        }

        @Test
        @DisplayName("should throw forbidden when user in different tenant")
        void getUserById_DifferentTenant_ThrowsForbidden() {
            // Given
            Tenant otherTenant = TestDataFactory.createTenant("other-org-id", "other-tenant", "Other");
            User otherUser = TestDataFactory.createUser("other-kc-id", "other@example.com");
            otherUser.addTenant(otherTenant);

            when(userRepository.findById(otherUser.getId())).thenReturn(Optional.of(otherUser));

            // When/Then
            assertThatThrownBy(() -> userService.getUserById(otherUser.getId()))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                    });
        }

        @Test
        @DisplayName("should throw not found when user does not exist")
        void getUserById_NotFound() {
            // Given
            UUID userId = UUID.randomUUID();
            when(userRepository.findById(userId)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> userService.getUserById(userId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND);
                    });
        }
    }

    @Nested
    @DisplayName("getUsersInCurrentTenant()")
    class GetUsersInCurrentTenantTests {

        @Test
        @DisplayName("should return users in current tenant")
        void getUsersInCurrentTenant_Success() {
            // Given
            User anotherUser = TestDataFactory.createUser("another-kc-id", "another@example.com");
            anotherUser.addTenant(testTenant);

            when(tenantRepository.findByKeycloakOrgId(DEFAULT_KEYCLOAK_TENANT_ID))
                    .thenReturn(Optional.of(testTenant));
            when(userRepository.findByTenant(testTenant))
                    .thenReturn(List.of(testUser, anotherUser));

            // When
            List<UserResponse> users = userService.getUsersInCurrentTenant();

            // Then
            assertThat(users).hasSize(2);
        }

        @Test
        @DisplayName("should throw tenant not found when no tenant context")
        void getUsersInCurrentTenant_NoTenant_ThrowsNotFound() {
            // Given
            setTenantContext(null, null, DEFAULT_KEYCLOAK_USER_ID, DEFAULT_EMAIL);

            // When/Then
            assertThatThrownBy(() -> userService.getUsersInCurrentTenant())
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.TENANT_NOT_FOUND);
                    });
        }
    }

    @Nested
    @DisplayName("updateUser()")
    class UpdateUserTests {

        @Test
        @DisplayName("should update user successfully")
        void updateUser_Success() {
            // Given
            UUID userId = testUser.getId();
            UpdateUserRequest request = TestDataFactory.createUpdateUserRequest();

            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(userRepository.save(any(User.class))).thenReturn(testUser);

            // When
            UserResponse response = userService.updateUser(userId, request);

            // Then
            assertThat(response).isNotNull();
            verify(keycloakUserService).updateUser(
                    eq(testUser.getKeycloakId()),
                    eq(request.getFirstName()),
                    eq(request.getLastName())
            );
        }

        @Test
        @DisplayName("should throw forbidden when updating another user")
        void updateUser_OtherUser_ThrowsForbidden() {
            // Given
            User otherUser = TestDataFactory.createUser("other-kc-id", "other@example.com");
            otherUser.addTenant(testTenant);
            UpdateUserRequest request = TestDataFactory.createUpdateUserRequest();

            when(userRepository.findById(otherUser.getId())).thenReturn(Optional.of(otherUser));

            // When/Then
            assertThatThrownBy(() -> userService.updateUser(otherUser.getId(), request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                    });

            verify(userRepository, never()).save(any(User.class));
        }

        @Test
        @DisplayName("should succeed even when Keycloak sync fails")
        void updateUser_KeycloakSyncFails_Succeeds() {
            // Given
            UUID userId = testUser.getId();
            UpdateUserRequest request = TestDataFactory.createUpdateUserRequest();

            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
            when(userRepository.save(any(User.class))).thenReturn(testUser);
            doThrow(new RuntimeException("Keycloak unavailable"))
                    .when(keycloakUserService).updateUser(any(), any(), any());

            // When
            UserResponse response = userService.updateUser(userId, request);

            // Then
            assertThat(response).isNotNull();
            verify(userRepository).save(any(User.class));
        }
    }

    @Nested
    @DisplayName("getUserOrganizations()")
    class GetUserOrganizationsTests {

        @Test
        @DisplayName("should return organizations for own user")
        void getUserOrganizations_Success() {
            // Given
            UUID userId = testUser.getId();
            when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

            // When
            List<TenantResponse> orgs = userService.getUserTenants(userId);

            // Then
            assertThat(orgs).hasSize(1);
            assertThat(orgs.get(0).getAlias()).isEqualTo(testTenant.getAlias());
        }

        @Test
        @DisplayName("should throw forbidden for other user's organizations")
        void getUserOrganizations_OtherUser_ThrowsForbidden() {
            // Given
            User otherUser = TestDataFactory.createUser("other-kc-id", "other@example.com");
            otherUser.addTenant(testTenant);

            when(userRepository.findById(otherUser.getId())).thenReturn(Optional.of(otherUser));

            // When/Then
            assertThatThrownBy(() -> userService.getUserTenants(otherUser.getId()))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                    });
        }
    }

    @Nested
    @DisplayName("getCurrentUserOrganizations()")
    class GetCurrentUserOrganizationsTests {

        @Test
        @DisplayName("should return current user's organizations")
        void getCurrentUserOrganizations_Success() {
            // Given
            when(userRepository.findByKeycloakId(DEFAULT_KEYCLOAK_USER_ID))
                    .thenReturn(Optional.of(testUser));

            // When
            List<TenantResponse> orgs = userService.getCurrentUserTenants();

            // Then
            assertThat(orgs).hasSize(1);
        }

        @Test
        @DisplayName("should throw unauthorized when no context")
        void getCurrentUserOrganizations_NoContext_ThrowsUnauthorized() {
            // Given
            clearContext();

            // When/Then
            assertThatThrownBy(() -> userService.getCurrentUserTenants())
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.UNAUTHORIZED);
                    });
        }
    }
}

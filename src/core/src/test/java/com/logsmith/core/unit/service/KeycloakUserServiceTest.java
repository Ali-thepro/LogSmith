package com.logsmith.core.unit.service;

import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.service.keycloak.KeycloakUserService;
import com.logsmith.core.unit.base.BaseUnitTest;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.UserRepresentation;
import org.mockito.Mock;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("KeycloakUserService Tests")
class KeycloakUserServiceTest extends BaseUnitTest {

    @Mock
    private Keycloak keycloakAdminClient;

    @Mock
    private RealmResource realmResource;

    @Mock
    private UsersResource usersResource;

    @Mock
    private UserResource userResource;

    @Mock
    private Response response;

    private KeycloakUserService keycloakUserService;

    private static final String REALM = "logsmith";

    @BeforeEach
    void setUp() {
        keycloakUserService = new KeycloakUserService(keycloakAdminClient, REALM);
        when(keycloakAdminClient.realm(REALM)).thenReturn(realmResource);
        when(realmResource.users()).thenReturn(usersResource);
    }

    @Nested
    @DisplayName("createUser()")
    class CreateUserTests {

        @Test
        @DisplayName("should create user successfully")
        void createUser_Success() {
            // Given
            String email = "test@example.com";
            String userId = "user-123";

            when(usersResource.searchByEmail(email, true)).thenReturn(Collections.emptyList());
            when(usersResource.create(any(UserRepresentation.class))).thenReturn(response);
            when(response.getStatus()).thenReturn(201);
            when(response.getHeaderString("Location")).thenReturn("http://localhost/users/" + userId);

            // When
            String result = keycloakUserService.createUser(email, "password", "Test", "User");

            // Then
            assertThat(result).isEqualTo(userId);
            verify(usersResource).create(any(UserRepresentation.class));
        }

        @Test
        @DisplayName("should throw exception when user already exists by email search")
        void createUser_UserExistsBySearch_ThrowsException() {
            // Given
            String email = "existing@example.com";
            UserRepresentation existingUser = new UserRepresentation();
            existingUser.setEmail(email);

            when(usersResource.searchByEmail(email, true)).thenReturn(List.of(existingUser));

            // When/Then
            assertThatThrownBy(() -> keycloakUserService.createUser(email, "password", "Test", "User"))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.USER_EXISTS);
                    });

            verify(usersResource, never()).create(any(UserRepresentation.class));
        }

        @Test
        @DisplayName("should throw exception when Keycloak returns 409 conflict")
        void createUser_ConflictResponse_ThrowsException() {
            // Given
            String email = "test@example.com";

            when(usersResource.searchByEmail(email, true)).thenReturn(Collections.emptyList());
            when(usersResource.create(any(UserRepresentation.class))).thenReturn(response);
            when(response.getStatus()).thenReturn(409);

            // When/Then
            assertThatThrownBy(() -> keycloakUserService.createUser(email, "password", "Test", "User"))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.USER_EXISTS);
                    });
        }

        @Test
        @DisplayName("should throw exception when Keycloak returns error status")
        void createUser_ErrorResponse_ThrowsException() {
            // Given
            String email = "test@example.com";

            when(usersResource.searchByEmail(email, true)).thenReturn(Collections.emptyList());
            when(usersResource.create(any(UserRepresentation.class))).thenReturn(response);
            when(response.getStatus()).thenReturn(500);

            // When/Then
            assertThatThrownBy(() -> keycloakUserService.createUser(email, "password", "Test", "User"))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });
        }

        @Test
        @DisplayName("should throw exception on Keycloak communication error")
        void createUser_CommunicationError_ThrowsException() {
            // Given
            String email = "test@example.com";

            when(usersResource.searchByEmail(email, true)).thenReturn(Collections.emptyList());
            when(usersResource.create(any(UserRepresentation.class)))
                    .thenThrow(new RuntimeException("Connection failed"));

            // When/Then
            assertThatThrownBy(() -> keycloakUserService.createUser(email, "password", "Test", "User"))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });
        }
    }

    @Nested
    @DisplayName("sendVerificationEmail()")
    class SendVerificationEmailTests {

        @Test
        @DisplayName("should send verification email successfully")
        void sendVerificationEmail_Success() {
            // Given
            String userId = "user-123";
            when(usersResource.get(userId)).thenReturn(userResource);

            // When
            keycloakUserService.sendVerificationEmail(userId);

            // Then
            verify(userResource).sendVerifyEmail();
        }

        @Test
        @DisplayName("should throw exception on failure")
        void sendVerificationEmail_Failure_ThrowsException() {
            // Given
            String userId = "user-123";
            when(usersResource.get(userId)).thenReturn(userResource);
            doThrow(new RuntimeException("Email service unavailable"))
                    .when(userResource).sendVerifyEmail();

            // When/Then
            assertThatThrownBy(() -> keycloakUserService.sendVerificationEmail(userId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });
        }
    }

    @Nested
    @DisplayName("deleteUser()")
    class DeleteUserTests {

        @Test
        @DisplayName("should delete user successfully")
        void deleteUser_Success() {
            // Given
            String userId = "user-123";

            // When
            keycloakUserService.deleteUser(userId);

            // Then
            verify(usersResource).delete(userId);
        }

        @Test
        @DisplayName("should handle deletion failure gracefully")
        void deleteUser_Failure_NoException() {
            // Given
            String userId = "user-123";
            doThrow(new RuntimeException("Not found"))
                    .when(usersResource).delete(userId);

            // When/Then - should not throw
            keycloakUserService.deleteUser(userId);

            verify(usersResource).delete(userId);
        }
    }

    @Nested
    @DisplayName("updateUser()")
    class UpdateUserTests {

        @Test
        @DisplayName("should update user successfully")
        void updateUser_Success() {
            // Given
            String userId = "user-123";
            UserRepresentation user = new UserRepresentation();
            user.setFirstName("Old");
            user.setLastName("Name");

            when(usersResource.get(userId)).thenReturn(userResource);
            when(userResource.toRepresentation()).thenReturn(user);

            // When
            keycloakUserService.updateUser(userId, "New", "Name");

            // Then
            verify(userResource).update(any(UserRepresentation.class));
            assertThat(user.getFirstName()).isEqualTo("New");
            assertThat(user.getLastName()).isEqualTo("Name");
        }

        @Test
        @DisplayName("should throw exception on update failure")
        void updateUser_Failure_ThrowsException() {
            // Given
            String userId = "user-123";
            UserRepresentation user = new UserRepresentation();

            when(usersResource.get(userId)).thenReturn(userResource);
            when(userResource.toRepresentation()).thenReturn(user);
            doThrow(new RuntimeException("Update failed"))
                    .when(userResource).update(any(UserRepresentation.class));

            // When/Then
            assertThatThrownBy(() -> keycloakUserService.updateUser(userId, "New", "Name"))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });
        }

        @Test
        @DisplayName("should only update provided fields")
        void updateUser_PartialUpdate_Success() {
            // Given
            String userId = "user-123";
            UserRepresentation user = new UserRepresentation();
            user.setFirstName("Original");
            user.setLastName("Name");

            when(usersResource.get(userId)).thenReturn(userResource);
            when(userResource.toRepresentation()).thenReturn(user);

            // When
            keycloakUserService.updateUser(userId, null, "NewLast");

            // Then
            verify(userResource).update(any(UserRepresentation.class));
            assertThat(user.getFirstName()).isEqualTo("Original");
            assertThat(user.getLastName()).isEqualTo("NewLast");
        }
    }
}

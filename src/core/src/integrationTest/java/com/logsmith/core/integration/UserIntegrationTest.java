package com.logsmith.core.integration;

import com.logsmith.core.dto.request.UpdateUserRequest;
import com.logsmith.core.dto.response.UserResponse;
import com.logsmith.core.entity.User;
import com.logsmith.core.integration.base.BaseIntegrationTest;
import com.logsmith.core.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

class UserIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("GET /users/me: returns the authenticated user's profile")
    void getCurrentUser_returnsAuthenticatedUserProfile() {
        get("/users/me")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.email").isEqualTo(testUser.getEmail())
                .jsonPath("$.displayName").isEqualTo("Test User")
                .jsonPath("$.id").isEqualTo(testUser.getId().toString());
    }

    @Test
    @DisplayName("GET /users/me: unauthenticated request returns 401")
    void getCurrentUser_unauthenticated_returns401() {
        getUnauthenticated("/users/me").expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("GET /users: lists all users in the current tenant")
    void listUsersInTenant_includesTestUser() {
        get("/users")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[?(@.email == '" + testUser.getEmail() + "')]").exists();
    }

    @Test
    @DisplayName("GET /users: tenant isolation — second tenant only sees its own users")
    void listUsersInTenant_tenantIsolation() {
        String secondRunId = uniqueId();
        var otherTenant = createTenant("user-isolation-tenant-" + secondRunId);
        var otherUser = createUser(
                "isolated-user-" + secondRunId + "@test.com",
                "Isolated", "User",
                otherTenant
        );

        // testUser sees only themselves in their tenant
        get("/users")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[?(@.email == '" + otherUser.getEmail() + "')]").doesNotExist();

        // otherUser sees only themselves in their tenant
        getAs(otherUser.getEmail(), TEST_PASSWORD, "/users")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[?(@.email == '" + testUser.getEmail() + "')]").doesNotExist();
    }

    @Test
    @DisplayName("GET /users/{id}: returns the correct user by ID")
    void getUserById_returnsCorrectUser() {
        get("/users/" + testUser.getId())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(testUser.getId().toString())
                .jsonPath("$.email").isEqualTo(testUser.getEmail());
    }

    @Test
    @DisplayName("PUT /users/{id}: persists updated first and last name to DB")
    void updateUser_persistsNameChangesToDatabase() {
        put("/users/" + testUser.getId(), new UpdateUserRequest("Updated", "Name"))
                .expectStatus().isOk()
                .expectBody(UserResponse.class)
                .consumeWith(result -> {
                    UserResponse body = result.getResponseBody();
                    assertThat(body).isNotNull();
                    assertThat(body.getFirstName()).isEqualTo("Updated");
                    assertThat(body.getLastName()).isEqualTo("Name");
                });

        User persisted = userRepository.findById(testUser.getId()).orElseThrow();
        assertThat(persisted.getFirstName()).isEqualTo("Updated");
        assertThat(persisted.getLastName()).isEqualTo("Name");
    }

    @Test
    @DisplayName("GET /users/{id}: returns 404 for unknown user ID")
    void getUserById_unknownId_returns404() {
        get("/users/" + java.util.UUID.randomUUID())
                .expectStatus().isNotFound();
    }
}

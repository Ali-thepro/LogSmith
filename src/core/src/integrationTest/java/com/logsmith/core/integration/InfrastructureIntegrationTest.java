package com.logsmith.core.integration;

import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.User;
import com.logsmith.core.integration.base.BaseIntegrationTest;
import com.logsmith.core.integration.util.KeycloakTestUtils;
import com.logsmith.core.repository.TenantRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.RealmRepresentation;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class InfrastructureIntegrationTest extends BaseIntegrationTest {

    @Autowired
    private TenantRepository tenantRepository;

    @Test
    @DisplayName("PostgreSQL: Should persist and retrieve a tenant entity")
    void postgresContainerShouldBeRunningAndAccessible() {
        // Given - testTenant already created in @BeforeEach

        // When
        Tenant retrieved = tenantRepository.findById(testTenant.getId()).orElse(null);

        // Then
        assertThat(retrieved).isNotNull();
        assertThat(retrieved.getName()).isEqualTo("test-org-" + testRunId);
        assertThat(retrieved.getKeycloakOrgId()).isEqualTo(testTenant.getKeycloakOrgId());
    }

    @Test
    @DisplayName("Keycloak: Should be accessible and have logsmith realm imported")
    void keycloakContainerShouldBeRunningWithRealmImported() {
        // Given
        Keycloak adminClient = KeycloakTestUtils.createAdminClient(getKeycloakUrl());

        // When
        RealmRepresentation realm = adminClient.realm("logsmith").toRepresentation();

        // Then
        assertThat(realm).isNotNull();
        assertThat(realm.getRealm()).isEqualTo("logsmith");
        assertThat(realm.isEnabled()).isTrue();

        adminClient.close();
    }

    @Test
    @DisplayName("Keycloak: Should issue access token for test user")
    void keycloakShouldIssueAccessTokenForTestUser() {
        // When
        String accessToken = getAccessToken();

        // Then
        assertThat(accessToken).isNotNull();
        assertThat(accessToken).isNotBlank();
    }

    @Test
    @DisplayName("Keycloak: Organization should be created with real ID")
    void keycloakOrganizationShouldBeCreatedWithRealId() {
        String orgId = testTenant.getKeycloakOrgId();

        assertThat(orgId).isNotNull();
        assertThat(orgId).isNotBlank();

        // Verify it's a valid UUID
        assertThat(UUID.fromString(orgId)).isNotNull();
    }

    @Test
    @DisplayName("Spring Boot: Application context loads with testcontainers")
    void applicationContextShouldLoadSuccessfully() {
        assertThat(tenantRepository).isNotNull();
        assertThat(testTenant).isNotNull();
        assertThat(testUser).isNotNull();
    }

    @Test
    @DisplayName("Security: Unauthenticated request should return 401")
    void unauthenticatedRequestShouldReturn401() {
        getUnauthenticated("/api/users/me")
                .expectStatus().isUnauthorized();
    }

    @Test
    @DisplayName("Security: Authenticated request should return user with email")
    void authenticatedRequestShouldReturnUserWithEmail() {
        get("/api/users/me")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.email").isEqualTo(testUser.getEmail());
    }

    @Test
    @DisplayName("Keycloak: Test user should be created fresh for each test")
    void testUserShouldBeCreatedFreshForEachTest() {
        assertThat(testUser).isNotNull();

        // Verify test user has a unique email
        assertThat(testUser.getEmail()).isEqualTo("test-user-" + testRunId + "@test.com");

        // Verify keycloak ID is set
        assertThat(testUser.getKeycloakId()).isNotNull();
        assertThat(testUser.getKeycloakId()).isNotBlank();
    }

    @Test
    @DisplayName("Create user and authenticate")
    void transactionalUserShouldBeCreatedAndAuthenticated() {
        String transactionalUserEmail = "transactional-user@test.com";
        String password = "password123";
        User user = createUser(transactionalUserEmail, password, "Transactional", "User", testTenant);

        assertThat(user).isNotNull();
        assertThat(user.getEmail()).isEqualTo(transactionalUserEmail);

        String token = getAccessToken(transactionalUserEmail, password);
        assertThat(token).isNotBlank();

        getAs(transactionalUserEmail, password, "/api/users/me")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.email").isEqualTo(transactionalUserEmail);
    }
}

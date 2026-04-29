package com.logsmith.core.integration.base;

import com.logsmith.core.entity.Permission;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.TenantRole;
import com.logsmith.core.entity.User;
import com.logsmith.core.entity.UserTenantRole;
import com.logsmith.core.integration.util.KeycloakTestUtils;
import com.logsmith.core.repository.PermissionRepository;
import com.logsmith.core.repository.TenantRepository;
import com.logsmith.core.repository.TenantRoleRepository;
import com.logsmith.core.repository.UserRepository;
import com.logsmith.core.repository.UserTenantRoleRepository;
import dasniko.testcontainers.keycloak.KeycloakContainer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.keycloak.admin.client.Keycloak;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@ActiveProfiles("integration")
public abstract class BaseIntegrationTest {

    protected static final String TEST_PASSWORD = "test-password-123";

    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.1-alpine")
            .withDatabaseName("logsmith_test")
            .withUsername("logsmith")
            .withPassword("logsmith");

    private static final int APP_PORT = 18082;

    static final KeycloakContainer keycloak = new KeycloakContainer("quay.io/keycloak/keycloak:26.5.2")
            .withProviderLibsFrom(List.of(new File("../logsmith-spi/build/libs/logsmith-spi-1.0.0.jar")))
            .withRealmImportFile("logsmith-realm.json")
            .withAdminUsername("admin")
            .withAdminPassword("admin")
            .withEnv("LOGSMITH_CORE_INTERNAL_URL", "http://host.testcontainers.internal:" + APP_PORT + "/internal/users/")
            .withEnv("LOGSMITH_INTERNAL_SECRET", "dev-internal-secret");

    @BeforeAll
    static void startContainers() {
        Testcontainers.exposeHostPorts(APP_PORT);
        if (!postgres.isRunning()) postgres.start();
        if (!keycloak.isRunning()) keycloak.start();
    }


    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private PermissionRepository permissionRepository;

    @Autowired
    private TenantRoleRepository tenantRoleRepository;

    @Autowired
    private UserTenantRoleRepository userTenantRoleRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    protected Tenant testTenant;
    protected User testUser;
    protected String testRunId;
    private String testUserEmail;
    private String testUserPassword;

    private final List<String> keycloakUserIdsToCleanup = new ArrayList<>();
    private final List<String> keycloakOrgIdsToCleanup = new ArrayList<>();

    private RestTestClient unauthenticatedClient;
    private RestTestClient cachedAuthenticatedClient;
    private String cachedAccessToken;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);

        String keycloakUrl = keycloak.getAuthServerUrl();
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri",
                () -> keycloakUrl + "/realms/logsmith");
        registry.add("keycloak.admin.server-url", () -> keycloakUrl);
        registry.add("keycloak.admin.realm", () -> "logsmith");
        registry.add("keycloak.admin.client-id", () -> "admin-cli");
        registry.add("keycloak.admin.username", () -> "admin");
        registry.add("keycloak.admin.password", () -> "admin");
    }

    @BeforeEach
    void setUp() {
        testRunId = uniqueId();

        unauthenticatedClient = RestTestClient.bindToServer()
                .baseUrl(getBaseUrl())
                .build();

        cachedAuthenticatedClient = null;
        cachedAccessToken = null;
        keycloakUserIdsToCleanup.clear();
        keycloakOrgIdsToCleanup.clear();

        String tenantName = "test-org-" + testRunId;
        String testOrganizationId = createKeycloakOrganization(tenantName);
        keycloakOrgIdsToCleanup.add(testOrganizationId);
        testTenant = saveTenantToDb(tenantName, tenantName, testOrganizationId);

        testUserEmail = "test-user-" + testRunId + "@test.com";
        testUserPassword = TEST_PASSWORD;
        String testUserKeycloakId = createKeycloakUser(testUserEmail, testUserPassword, "Test", "User");
        keycloakUserIdsToCleanup.add(testUserKeycloakId);
        addUserToKeycloakOrganization(testUserKeycloakId, testOrganizationId);
        testUser = saveUserToDb(testUserEmail, testUserKeycloakId, "Test", "User", testTenant);
        assignAdminRole(testUser, testTenant);
    }

    @AfterEach
    void tearDown() {
        cleanUpDatabase();
        cleanupKeycloakUsers();
        cleanupKeycloakOrganizations();
    }

    private void cleanUpDatabase() {
        jdbcTemplate.execute("""
        TRUNCATE TABLE
          users,
          tenants
        CASCADE
    """);
    }

    private void cleanupKeycloakUsers() {
        if (keycloakUserIdsToCleanup.isEmpty()) return;

        try (Keycloak adminClient = KeycloakTestUtils.createAdminClient(getKeycloakUrl())) {
            for (String keycloakId : keycloakUserIdsToCleanup) {
                KeycloakTestUtils.deleteUser(adminClient, keycloakId);
            }
        }
        keycloakUserIdsToCleanup.clear();
    }

    private void cleanupKeycloakOrganizations() {
        if (keycloakOrgIdsToCleanup.isEmpty()) return;

        try (Keycloak adminClient = KeycloakTestUtils.createAdminClient(getKeycloakUrl())) {
            for (String orgId : keycloakOrgIdsToCleanup) {
                KeycloakTestUtils.deleteOrganization(adminClient, orgId);
            }
        }
        keycloakOrgIdsToCleanup.clear();
    }

    private String createKeycloakOrganization(String name) {
        try (Keycloak adminClient = KeycloakTestUtils.createAdminClient(getKeycloakUrl())) {
            return KeycloakTestUtils.createKeycloakOrganization(adminClient, name);
        }
    }

    private String createKeycloakUser(String email, String password, String firstName, String lastName) {
        try (Keycloak adminClient = KeycloakTestUtils.createAdminClient(getKeycloakUrl())) {
            return KeycloakTestUtils.createUser(adminClient, email, password, firstName, lastName);
        }
    }

    private void addUserToKeycloakOrganization(String userId, String organizationId) {
        try (Keycloak adminClient = KeycloakTestUtils.createAdminClient(getKeycloakUrl())) {
            KeycloakTestUtils.addUserToOrganization(adminClient, organizationId, userId);
        }
    }

    private Tenant saveTenantToDb(String name, String alias, String keycloakOrgId) {
        Tenant tenant = Tenant.builder()
                .keycloakOrgId(keycloakOrgId)
                .name(name)
                .alias(alias)
                .build();
        return tenantRepository.save(tenant);
    }

    private User saveUserToDb(String email, String keycloakId, String firstName, String lastName, Tenant tenant) {
        User user = User.builder()
                .keycloakId(keycloakId)
                .email(email)
                .displayName(firstName + " " + lastName)
                .firstName(firstName)
                .lastName(lastName)
                .build();
        user.addTenant(tenant);
        return userRepository.save(user);
    }

    protected Tenant createTenant(String name) {
        name = name.toLowerCase().replace(" ", "-");
        String orgId = createKeycloakOrganization(name);
        keycloakOrgIdsToCleanup.add(orgId);
        return saveTenantToDb(name, name, orgId);
    }

    protected User createUser(String email, String firstName, String lastName, Tenant tenant) {
        return createUser(email, TEST_PASSWORD, firstName, lastName, tenant);
    }

    protected User createUser(String email, String password, String firstName, String lastName, Tenant tenant) {
        String keycloakId = createKeycloakUser(email, password, firstName, lastName);
        keycloakUserIdsToCleanup.add(keycloakId);
        addUserToKeycloakOrganization(keycloakId, tenant.getKeycloakOrgId());
        User user = saveUserToDb(email, keycloakId, firstName, lastName, tenant);
        assignAdminRole(user, tenant);
        return user;
    }

    protected void assignAdminRole(User user, Tenant tenant) {
        Set<Permission> allPermissions = new HashSet<>(permissionRepository.findAll());

        TenantRole adminRole = tenantRoleRepository
                .findByTenantAndName(tenant, "ADMIN")
                .orElseGet(() -> tenantRoleRepository.save(
                        TenantRole.builder()
                                .tenant(tenant)
                                .name("ADMIN")
                                .description("Administrator with full access")
                                .isSystem(true)
                                .isImmutable(true)
                                .permissions(allPermissions)
                                .build()
                ));

        if (!userTenantRoleRepository.existsByUserAndTenantAndTenantRole(user, tenant, adminRole)) {
            userTenantRoleRepository.save(
                    UserTenantRole.builder()
                            .user(user)
                            .tenant(tenant)
                            .tenantRole(adminRole)
                            .build()
            );
        }
    }

    protected RestTestClient http() {
        return unauthenticatedClient;
    }

    protected RestTestClient authenticatedHttp() {
        if (cachedAuthenticatedClient == null) {
            cachedAuthenticatedClient = RestTestClient.bindToServer()
                    .baseUrl(getBaseUrl())
                    .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + getAccessToken())
                    .build();
        }
        return cachedAuthenticatedClient;
    }

    protected RestTestClient authenticatedHttp(HttpHeaders additionalHeaders) {
        RestTestClient.Builder builder = RestTestClient.bindToServer()
            .baseUrl(getBaseUrl())
            .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + getAccessToken());

        additionalHeaders.forEach((name, values) ->
            values.forEach(value -> builder.defaultHeader(name, value)));

        return builder.build();
}

    protected RestTestClient authenticatedHttp(String email, String password) {
        return RestTestClient.bindToServer()
                .baseUrl(getBaseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + getAccessToken(email, password))
                .build();
    }

    protected RestTestClient.ResponseSpec get(String uri) {
        return authenticatedHttp()
                .get()
                .uri(uri)
                .exchange();
    }

    protected RestTestClient.ResponseSpec post(String uri, Object body) {
        return authenticatedHttp()
                .post()
                .uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange();
    }

    protected RestTestClient.ResponseSpec put(String uri, Object body) {
        return authenticatedHttp()
                .put()
                .uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange();
    }

    protected RestTestClient.ResponseSpec delete(String uri) {
        return authenticatedHttp()
                .delete()
                .uri(uri)
                .exchange();
    }

    protected RestTestClient.ResponseSpec getUnauthenticated(String uri) {
        return http()
                .get()
                .uri(uri)
                .exchange();
    }

    protected RestTestClient.ResponseSpec getAs(String email, String password, String uri) {
        return authenticatedHttp(email, password)
                .get()
                .uri(uri)
                .exchange();
    }

    protected RestTestClient.ResponseSpec postAs(String email, String password, String uri, Object body) {
        return authenticatedHttp(email, password)
                .post()
                .uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange();
    }

    protected RestTestClient.ResponseSpec putAs(String email, String password, String uri, Object body) {
        return authenticatedHttp(email, password)
                .put()
                .uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange();
    }

    protected RestTestClient.ResponseSpec deleteAs(String email, String password, String uri) {
        return authenticatedHttp(email, password)
                .delete()
                .uri(uri)
                .exchange();
    }


    protected String getAccessToken() {
        if (cachedAccessToken == null) {
            cachedAccessToken = KeycloakTestUtils.getAccessToken(getKeycloakUrl(), testUserEmail, testUserPassword);
        }
        return cachedAccessToken;
    }

    protected String getAccessToken(String email, String password) {
        return KeycloakTestUtils.getAccessToken(getKeycloakUrl(), email, password);
    }

    protected String getKeycloakUrl() {
        return keycloak.getAuthServerUrl();
    }

    protected String getBaseUrl() {
        return "http://localhost:" + port;
    }

    protected String uniqueId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }
}

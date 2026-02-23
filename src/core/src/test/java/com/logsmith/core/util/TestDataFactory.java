package com.logsmith.core.util;

import com.logsmith.core.dto.request.CreateParserProfileRequest;
import com.logsmith.core.dto.request.CreateServiceRequest;
import com.logsmith.core.dto.request.CreateTenantRequest;
import com.logsmith.core.dto.request.IngestionKeyRequest;
import com.logsmith.core.dto.request.InviteUserRequest;
import com.logsmith.core.dto.request.RegistrationRequest;
import com.logsmith.core.dto.request.UpdateParserProfileRequest;
import com.logsmith.core.dto.request.UpdateServiceRequest;
import com.logsmith.core.dto.request.UpdateTenantRequest;
import com.logsmith.core.dto.request.UpdateUserRequest;
import com.logsmith.core.dto.response.InvitationResponse;
import com.logsmith.core.dto.response.InvitationStatus;
import com.logsmith.core.dto.webhook.KeycloakSyncWebhookEvent;
import com.logsmith.core.entity.IngestionKey;
import com.logsmith.core.entity.LogFormat;
import com.logsmith.core.entity.LogService;
import com.logsmith.core.entity.ParserProfile;
import com.logsmith.core.entity.ParserProfileHistory;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.User;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class TestDataFactory {

    private TestDataFactory() {}

    // User factory methods
    public static User createUser() {
        return createUser(UUID.randomUUID().toString(), "user@example.com");
    }

    public static User createUser(String keycloakId, String email) {
        User user = User.builder()
                .keycloakId(keycloakId)
                .email(email)
                .firstName("Test")
                .lastName("User")
                .displayName("Test User")
                .isActive(true)
                .tenants(new ArrayList<>())
                .build();
        setEntityId(user);
        return user;
    }

    public static User createUserWithTenant(Tenant tenant) {
        User user = createUser();
        user.addTenant(tenant);
        return user;
    }

    public static User createUserWithMultipleTenants(Tenant tenant1, Tenant tenant2) {
        User user = createUser();
        user.addTenant(tenant1);
        user.addTenant(tenant2);
        return user;
    }

    // Tenant factory methods
    public static Tenant createTenant() {
        return createTenant("test-tenant", "Test Tenant");
    }

    public static Tenant createTenant(String alias, String name) {
        return createTenant(UUID.randomUUID().toString(), alias, name);
    }

    public static Tenant createTenant(String keycloakOrgId, String alias, String name) {
        Tenant tenant = Tenant.builder()
                .keycloakOrgId(keycloakOrgId)
                .alias(alias)
                .name(name)
                .domains(new ArrayList<>(List.of("example.com")))
                .hotRetentionDays(7)
                .coldRetentionDays(90)
                .isActive(true)
                .users(new ArrayList<>())
                .build();
        setEntityId(tenant);
        return tenant;
    }

    // Registration request factory methods
    public static RegistrationRequest createRegistrationRequest() {
        return createRegistrationRequest("newuser@example.com", "Acme Corp");
    }

    public static RegistrationRequest createRegistrationRequest(String email, String tenantName) {
        return RegistrationRequest.builder()
                .email(email)
                .password("SecurePassword123!")
                .firstName("John")
                .lastName("Doe")
                .tenantName(tenantName)
                .domains(List.of("acme.com"))
                .build();
    }

    // Update request factory methods
    public static UpdateUserRequest createUpdateUserRequest() {
        return UpdateUserRequest.builder()
                .firstName("Updated")
                .lastName("User")
                .build();
    }

    public static UpdateTenantRequest createUpdateTenantRequest() {
        return UpdateTenantRequest.builder()
                .name("Updated Tenant")
                .hotRetentionDays(14)
                .coldRetentionDays(180)
                .domains(List.of("updated.com"))
                .build();
    }

    // Create tenant request factory methods
    public static CreateTenantRequest createCreateTenantRequest() {
        return createCreateTenantRequest("New Organization");
    }

    public static CreateTenantRequest createCreateTenantRequest(String name) {
        return CreateTenantRequest.builder()
                .name(name)
                .domains(List.of("neworg.com"))
                .build();
    }

    public static CreateTenantRequest createCreateTenantRequest(String name, List<String> domains) {
        return CreateTenantRequest.builder()
                .name(name)
                .domains(domains)
                .build();
    }

    public static InviteUserRequest createInviteUserRequest() {
        return createInviteUserRequest("invited@example.com");
    }

    public static InviteUserRequest createInviteUserRequest(String email) {
        return InviteUserRequest.builder()
                .email(email)
                .build();
    }

    public static InvitationResponse createInvitationResponse(String id, String email) {
        return InvitationResponse.builder()
                .id(id)
                .tenantId(UUID.randomUUID().toString())
                .email(email)
                .firstName("Invited")
                .lastName("User")
                .sentDate(Instant.now())
                .expiresAt(Instant.now().plusSeconds(86400 * 7))
                .status(InvitationStatus.PENDING)
                .inviteLink("http://localhost:8180/invite/" + id)
                .build();
    }

    public static List<InvitationResponse> createInvitationResponseList(int count) {
        List<InvitationResponse> invitations = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            invitations.add(createInvitationResponse(
                    UUID.randomUUID().toString(),
                    "invited" + i + "@example.com"
            ));
        }
        return invitations;
    }

    // Webhook event factory methods
    public static KeycloakSyncWebhookEvent createMembershipAddedEvent() {
        return createMembershipAddedEvent(
                UUID.randomUUID().toString(),
                "user@example.com",
                UUID.randomUUID().toString(),
                "test-org"
        );
    }

    public static KeycloakSyncWebhookEvent createMembershipAddedEvent(
            String keycloakUserId, String email, String keycloakOrgId, String orgAlias) {
        return new KeycloakSyncWebhookEvent(
                "MEMBERSHIP_CHANGE",
                "CREATE",
                keycloakUserId,
                email,
                "Test",
                "User",
                keycloakOrgId,
                orgAlias,
                "Test Organization",
                System.currentTimeMillis()
        );
    }

    public static KeycloakSyncWebhookEvent createMembershipRemovedEvent(
            String keycloakUserId, String keycloakOrgId) {
        return new KeycloakSyncWebhookEvent(
                "MEMBERSHIP_CHANGE",
                "DELETE",
                keycloakUserId,
                null,
                null,
                null,
                keycloakOrgId,
                null,
                null,
                System.currentTimeMillis()
        );
    }

    public static KeycloakSyncWebhookEvent createUserRegisteredEvent(String keycloakUserId, String email) {
        return new KeycloakSyncWebhookEvent(
                "USER_REGISTERED",
                "CREATE",
                keycloakUserId,
                email,
                "New",
                "User",
                null,
                null,
                null,
                System.currentTimeMillis()
        );
    }

    public static KeycloakSyncWebhookEvent createUserUpdatedEvent(String keycloakUserId, String email) {
        return new KeycloakSyncWebhookEvent(
                "USER_UPDATED",
                "UPDATE",
                keycloakUserId,
                email,
                "Updated",
                "User",
                null,
                null,
                null,
                System.currentTimeMillis()
        );
    }

    // LogService factory methods
    public static LogService createLogService(Tenant tenant) {
        LogService logService = LogService.builder()
                .tenant(tenant)
                .name("Test Service")
                .description("Test Description")
                .build();
        setEntityFields(logService);
        return logService;
    }

    public static CreateServiceRequest createCreateServiceRequest() {
        return createCreateServiceRequest("Test Service", "Test Description");
    }

    public static CreateServiceRequest createCreateServiceRequest(String name, String description) {
        return CreateServiceRequest.builder()
                .name(name)
                .description(description)
                .build();
    }

    public static UpdateServiceRequest createUpdateServiceRequest() {
        return UpdateServiceRequest.builder()
                .name("Updated Service")
                .description("Updated Description")
                .build();
    }

    // IngestionKey factory methods
    public static IngestionKey createIngestionKey(Tenant tenant, LogService logService) {
        IngestionKey key = IngestionKey.builder()
                .tenant(tenant)
                .logService(logService)
                .name("Test Key")
                .keyPrefix("lsk_test")
                .keyHash("test-hash-value-abc123def456abc123def456abc123def456abc123def456abc123def456a1b2")
                .build();
        setEntityFields(key);
        return key;
    }

    public static IngestionKeyRequest createIngestionKeyRequest() {
        return createIngestionKeyRequest("Test Key", UUID.randomUUID());
    }

    public static IngestionKeyRequest createIngestionKeyRequest(String name, UUID logServiceId) {
        return IngestionKeyRequest.builder()
                .name(name)
                .logServiceId(logServiceId)
                .build();
    }

    // ParserProfile factory methods
    public static ParserProfile createParserProfile(LogService logService) {
        ParserProfile profile = ParserProfile.builder()
                .logService(logService)
                .name("Test Parser Profile")
                .description("Test Description")
                .format(LogFormat.JSON)
                .timestampField("timestamp")
                .timestampFormat("yyyy-MM-dd'T'HH:mm:ss")
                .version(1)
                .build();
        setEntityFields(profile);
        return profile;
    }

    public static CreateParserProfileRequest createCreateParserProfileRequest() {
        return createCreateParserProfileRequest(UUID.randomUUID());
    }

    public static CreateParserProfileRequest createCreateParserProfileRequest(UUID serviceId) {
        return CreateParserProfileRequest.builder()
                .serviceId(serviceId)
                .name("Test Parser Profile")
                .description("Test Description")
                .format(LogFormat.JSON)
                .timestampField("timestamp")
                .timestampFormat("yyyy-MM-dd'T'HH:mm:ss")
                .build();
    }

    public static UpdateParserProfileRequest createUpdateParserProfileRequest() {
        return UpdateParserProfileRequest.builder()
                .name("Updated Parser Profile")
                .description("Updated Description")
                .format(LogFormat.REGEX)
                .timestampField("ts")
                .timestampFormat("epoch")
                .build();
    }

    public static ParserProfileHistory createParserProfileHistory(ParserProfile profile, int version) {
        ParserProfileHistory history = ParserProfileHistory.builder()
                .parserProfile(profile)
                .version(version)
                .name(profile.getName())
                .description(profile.getDescription())
                .format(profile.getFormat())
                .timestampField(profile.getTimestampField())
                .timestampFormat(profile.getTimestampFormat())
                .changedBy("test@example.com")
                .build();
        setEntityFields(history);
        return history;
    }

    // Helper methods
    private static void setEntityFields(Object entity) {
        try {
            var superClass = entity.getClass().getSuperclass();

            var idField = superClass.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(entity, UUID.randomUUID());

            var createdAtField = superClass.getDeclaredField("createdAt");
            createdAtField.setAccessible(true);
            createdAtField.set(entity, Instant.now());

            var updatedAtField = superClass.getDeclaredField("updatedAt");
            updatedAtField.setAccessible(true);
            updatedAtField.set(entity, Instant.now());
        } catch (Exception e) {
            throw new RuntimeException("Failed to set entity fields", e);
        }
    }

    private static void setEntityId(User user) {
        try {
            var idField = user.getClass().getSuperclass().getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(user, UUID.randomUUID());

            var createdAtField = user.getClass().getSuperclass().getDeclaredField("createdAt");
            createdAtField.setAccessible(true);
            createdAtField.set(user, Instant.now());

            var updatedAtField = user.getClass().getSuperclass().getDeclaredField("updatedAt");
            updatedAtField.setAccessible(true);
            updatedAtField.set(user, Instant.now());
        } catch (Exception e) {
            throw new RuntimeException("Failed to set entity ID", e);
        }
    }

    private static void setEntityId(Tenant tenant) {
        try {
            var idField = tenant.getClass().getSuperclass().getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(tenant, UUID.randomUUID());

            var createdAtField = tenant.getClass().getSuperclass().getDeclaredField("createdAt");
            createdAtField.setAccessible(true);
            createdAtField.set(tenant, Instant.now());

            var updatedAtField = tenant.getClass().getSuperclass().getDeclaredField("updatedAt");
            updatedAtField.setAccessible(true);
            updatedAtField.set(tenant, Instant.now());
        } catch (Exception e) {
            throw new RuntimeException("Failed to set entity ID", e);
        }
    }
}

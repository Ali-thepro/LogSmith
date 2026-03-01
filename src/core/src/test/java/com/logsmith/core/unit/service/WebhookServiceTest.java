package com.logsmith.core.unit.service;

import com.logsmith.core.dto.webhook.KeycloakSyncWebhookEvent;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.User;
import com.logsmith.core.repository.TenantRepository;
import com.logsmith.core.repository.UserRepository;
import com.logsmith.core.service.RoleService;
import com.logsmith.core.service.WebhookService;
import com.logsmith.core.unit.base.BaseUnitTest;
import com.logsmith.core.util.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("WebhookService Tests")
class WebhookServiceTest extends BaseUnitTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private RoleService roleService;

    @InjectMocks
    private WebhookService webhookService;

    private String keycloakUserId;
    private String keycloakOrgId;
    private User existingUser;
    private Tenant existingTenant;

    @BeforeEach
    void setUp() {
        keycloakUserId = UUID.randomUUID().toString();
        keycloakOrgId = UUID.randomUUID().toString();
        existingUser = TestDataFactory.createUser(keycloakUserId, "user@example.com");
        existingTenant = TestDataFactory.createTenant(keycloakOrgId, "test-org", "Test Org");
    }

    @Nested
    @DisplayName("MEMBERSHIP_CHANGE - CREATE")
    class MembershipAddedTests {

        @Test
        @DisplayName("should add existing user to existing tenant")
        void membershipAdded_ExistingUserAndTenant() {
            // Given
            KeycloakSyncWebhookEvent event = TestDataFactory.createMembershipAddedEvent(
                    keycloakUserId, "user@example.com", keycloakOrgId, "test-org"
            );
            when(tenantRepository.findByKeycloakOrgId(keycloakOrgId))
                    .thenReturn(Optional.of(existingTenant));
            when(userRepository.findByKeycloakId(keycloakUserId))
                    .thenReturn(Optional.of(existingUser));

            // When
            webhookService.handleSyncEvent(event);

            // Then
            verify(userRepository).save(existingUser);
            assertThat(existingUser.getTenants()).contains(existingTenant);
        }

        @Test
        @DisplayName("should create new user when not found")
        void membershipAdded_CreatesNewUser() {
            // Given
            KeycloakSyncWebhookEvent event = TestDataFactory.createMembershipAddedEvent(
                    keycloakUserId, "newuser@example.com", keycloakOrgId, "test-org"
            );
            when(tenantRepository.findByKeycloakOrgId(keycloakOrgId))
                    .thenReturn(Optional.of(existingTenant));
            when(userRepository.findByKeycloakId(keycloakUserId))
                    .thenReturn(Optional.empty());
            when(userRepository.save(any(User.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            webhookService.handleSyncEvent(event);

            // Then
            ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
            verify(userRepository, times(2)).save(userCaptor.capture());
            User createdUser = userCaptor.getAllValues().get(0);
            assertThat(createdUser.getKeycloakId()).isEqualTo(keycloakUserId);
            assertThat(createdUser.getEmail()).isEqualTo("newuser@example.com");
        }

        @Test
        @DisplayName("should create new tenant when not found")
        void membershipAdded_CreatesNewTenant() {
            // Given
            KeycloakSyncWebhookEvent event = TestDataFactory.createMembershipAddedEvent(
                    keycloakUserId, "user@example.com", keycloakOrgId, "new-org"
            );
            when(tenantRepository.findByKeycloakOrgId(keycloakOrgId))
                    .thenReturn(Optional.empty());
            when(userRepository.findByKeycloakId(keycloakUserId))
                    .thenReturn(Optional.of(existingUser));
            when(tenantRepository.save(any(Tenant.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            webhookService.handleSyncEvent(event);

            // Then
            ArgumentCaptor<Tenant> tenantCaptor = ArgumentCaptor.forClass(Tenant.class);
            verify(tenantRepository).save(tenantCaptor.capture());
            Tenant createdTenant = tenantCaptor.getValue();
            assertThat(createdTenant.getKeycloakOrgId()).isEqualTo(keycloakOrgId);
            assertThat(createdTenant.getAlias()).isEqualTo("new-org");
        }

        @Test
        @DisplayName("should not add user if already member")
        void membershipAdded_AlreadyMember_NoOp() {
            // Given
            existingUser.addTenant(existingTenant);
            KeycloakSyncWebhookEvent event = TestDataFactory.createMembershipAddedEvent(
                    keycloakUserId, "user@example.com", keycloakOrgId, "test-org"
            );
            when(tenantRepository.findByKeycloakOrgId(keycloakOrgId))
                    .thenReturn(Optional.of(existingTenant));
            when(userRepository.findByKeycloakId(keycloakUserId))
                    .thenReturn(Optional.of(existingUser));

            // When
            webhookService.handleSyncEvent(event);

            // Then
            verify(userRepository, never()).save(any(User.class));
        }

        @Test
        @DisplayName("should skip when org ID is missing")
        void membershipAdded_MissingOrgId_Skips() {
            // Given
            KeycloakSyncWebhookEvent event = new KeycloakSyncWebhookEvent(
                    "MEMBERSHIP_CHANGE",
                    "CREATE",
                    keycloakUserId,
                    "user@example.com",
                    "Test",
                    "User",
                    null, // missing org ID
                    null,
                    null,
                    System.currentTimeMillis()
            );

            // When
            webhookService.handleSyncEvent(event);

            // Then
            verify(userRepository, never()).save(any(User.class));
            verify(tenantRepository, never()).save(any(Tenant.class));
        }
    }


    @Nested
    @DisplayName("USER_REGISTERED")
    class UserRegisteredTests {

        @Test
        @DisplayName("should create new user")
        void userRegistered_CreatesNewUser() {
            // Given
            KeycloakSyncWebhookEvent event = TestDataFactory.createUserRegisteredEvent(
                    keycloakUserId, "newuser@example.com"
            );
            when(userRepository.findByKeycloakId(keycloakUserId))
                    .thenReturn(Optional.empty());
            when(userRepository.save(any(User.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            webhookService.handleSyncEvent(event);

            // Then
            ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
            verify(userRepository, times(2)).save(userCaptor.capture());
            User createdUser = userCaptor.getAllValues().get(0);
            assertThat(createdUser.getKeycloakId()).isEqualTo(keycloakUserId);
            assertThat(createdUser.getEmail()).isEqualTo("newuser@example.com");
        }


        @Test
        @DisplayName("should add user to org if provided")
        void userRegistered_WithOrg_AddsToTenant() {
            // Given
            KeycloakSyncWebhookEvent event = new KeycloakSyncWebhookEvent(
                    "USER_REGISTERED",
                    "CREATE",
                    keycloakUserId,
                    "user@example.com",
                    "Test",
                    "User",
                    keycloakOrgId,
                    "test-org",
                    "Test Org",
                    System.currentTimeMillis()
            );
            when(userRepository.findByKeycloakId(keycloakUserId))
                    .thenReturn(Optional.of(existingUser));
            when(tenantRepository.findByKeycloakOrgId(keycloakOrgId))
                    .thenReturn(Optional.of(existingTenant));

            // When
            webhookService.handleSyncEvent(event);

            // Then
            verify(userRepository).save(existingUser);
            assertThat(existingUser.getTenants()).contains(existingTenant);
        }
    }

    @Nested
    @DisplayName("USER_UPDATED")
    class UserUpdatedTests {

        @Test
        @DisplayName("should update existing user")
        void userUpdated_Success() {
            // Given
            KeycloakSyncWebhookEvent event = TestDataFactory.createUserUpdatedEvent(
                    keycloakUserId, "updated@example.com"
            );
            when(userRepository.findByKeycloakId(keycloakUserId))
                    .thenReturn(Optional.of(existingUser));

            // When
            webhookService.handleSyncEvent(event);

            // Then
            verify(userRepository).save(existingUser);
            assertThat(existingUser.getEmail()).isEqualTo("updated@example.com");
            assertThat(existingUser.getFirstName()).isEqualTo("Updated");
            assertThat(existingUser.getLastName()).isEqualTo("User");
        }

        @Test
        @DisplayName("should create user if not found")
        void userUpdated_UserNotFound_Creates() {
            // Given
            KeycloakSyncWebhookEvent event = TestDataFactory.createUserUpdatedEvent(
                    keycloakUserId, "newuser@example.com"
            );
            when(userRepository.findByKeycloakId(keycloakUserId))
                    .thenReturn(Optional.empty());
            when(userRepository.save(any(User.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            webhookService.handleSyncEvent(event);

            // Then
            ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
            verify(userRepository).save(userCaptor.capture());
            User createdUser = userCaptor.getValue();
            assertThat(createdUser.getKeycloakId()).isEqualTo(keycloakUserId);
        }
    }

    @Nested
    @DisplayName("Unknown Events")
    class UnknownEventTests {

        @Test
        @DisplayName("should handle unknown event type gracefully")
        void unknownEventType_NoOp() {
            // Given
            KeycloakSyncWebhookEvent event = new KeycloakSyncWebhookEvent(
                    "UNKNOWN_EVENT",
                    "CREATE",
                    keycloakUserId,
                    "user@example.com",
                    null,
                    null,
                    null,
                    null,
                    null,
                    System.currentTimeMillis()
            );

            // When
            webhookService.handleSyncEvent(event);

            // Then
            verify(userRepository, never()).save(any(User.class));
            verify(tenantRepository, never()).save(any(Tenant.class));
        }

        @Test
        @DisplayName("should handle DELETE membership operation as no-op")
        void membershipChange_DeleteOperation_DoesNothing() {
            // Given
            KeycloakSyncWebhookEvent event = TestDataFactory.createMembershipRemovedEvent(
                    keycloakUserId, keycloakOrgId
            );

            // When
            webhookService.handleSyncEvent(event);

            // Then
            verify(userRepository, never()).save(any(User.class));
            verify(tenantRepository, never()).save(any(Tenant.class));
        }

        @Test
        @DisplayName("should handle unknown membership operation gracefully")
        void unknownMembershipOperation_NoOp() {
            // Given
            KeycloakSyncWebhookEvent event = new KeycloakSyncWebhookEvent(
                    "MEMBERSHIP_CHANGE",
                    "UNKNOWN",
                    keycloakUserId,
                    "user@example.com",
                    null,
                    null,
                    keycloakOrgId,
                    null,
                    null,
                    System.currentTimeMillis()
            );

            // When
            webhookService.handleSyncEvent(event);

            // Then
            verify(userRepository, never()).save(any(User.class));
        }
    }
}

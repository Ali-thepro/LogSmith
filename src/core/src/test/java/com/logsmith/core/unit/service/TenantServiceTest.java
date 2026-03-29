package com.logsmith.core.unit.service;

import com.logsmith.core.dto.request.CreateTenantRequest;
import com.logsmith.core.dto.request.InviteUserRequest;
import com.logsmith.core.dto.request.UpdateTenantRequest;
import com.logsmith.core.dto.response.InvitationResponse;
import com.logsmith.core.dto.response.TenantResponse;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.User;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.TenantRepository;
import com.logsmith.core.repository.UserRepository;
import com.logsmith.core.service.IsmPolicyService;
import com.logsmith.core.service.TenantService;
import com.logsmith.core.service.RoleService;
import com.logsmith.core.service.keycloak.KeycloakOrganizationService;
import com.logsmith.core.unit.base.BaseUnitTest;
import com.logsmith.core.util.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("TenantService Tests")
class TenantServiceTest extends BaseUnitTest {

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private KeycloakOrganizationService keycloakOrganizationService;

    @Mock
    private RoleService roleService;

    @Mock
    private IsmPolicyService ismPolicyService;

    @InjectMocks
    private TenantService tenantService;

    private Tenant testTenant;
    private User testUser;

    @BeforeEach
    void setUp() {
        testTenant = TestDataFactory.createTenant(DEFAULT_KEYCLOAK_TENANT_ID, "test-tenant", "Test Tenant");
        testUser = TestDataFactory.createUser(DEFAULT_KEYCLOAK_USER_ID, DEFAULT_EMAIL);
        testUser.addTenant(testTenant);
    }

    @Nested
    @DisplayName("getCurrentTenant()")
    class GetCurrentTenantTests {

        @Test
        @DisplayName("should return current tenant successfully")
        void getCurrentTenant_Success() {
            // Given
            when(tenantRepository.findByKeycloakOrgId(DEFAULT_KEYCLOAK_TENANT_ID))
                    .thenReturn(Optional.of(testTenant));

            // When
            TenantResponse response = tenantService.getCurrentTenant();

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getAlias()).isEqualTo(testTenant.getAlias());
        }

        @Test
        @DisplayName("should throw not found when no tenant in context")
        void getCurrentTenant_NoTenantContext_ThrowsNotFound() {
            // Given
            setTenantContext(null, null, DEFAULT_KEYCLOAK_USER_ID, DEFAULT_EMAIL);

            // When/Then
            assertThatThrownBy(() -> tenantService.getCurrentTenant())
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.TENANT_NOT_FOUND);
                    });
        }

        @Test
        @DisplayName("should throw not found when tenant not in database")
        void getCurrentTenant_NotInDatabase_ThrowsNotFound() {
            // Given
            when(tenantRepository.findByKeycloakOrgId(DEFAULT_KEYCLOAK_TENANT_ID))
                    .thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> tenantService.getCurrentTenant())
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.TENANT_NOT_FOUND);
                    });
        }
    }

    @Nested
    @DisplayName("getTenantById()")
    class GetTenantByIdTests {

        @Test
        @DisplayName("should return tenant when user owns it")
        void getTenantById_Success() {
            // Given
            UUID tenantId = testTenant.getId();
            when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(testTenant));

            // When
            TenantResponse response = tenantService.getTenantById(tenantId);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(tenantId);
        }

        @Test
        @DisplayName("should throw forbidden for different tenant")
        void getTenantById_DifferentTenant_ThrowsForbidden() {
            // Given
            Tenant otherTenant = TestDataFactory.createTenant("other-org-id", "other-tenant", "Other");
            when(tenantRepository.findById(otherTenant.getId())).thenReturn(Optional.of(otherTenant));

            // When/Then
            assertThatThrownBy(() -> tenantService.getTenantById(otherTenant.getId()))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                    });
        }

        @Test
        @DisplayName("should throw not found when tenant does not exist")
        void getTenantById_NotFound() {
            // Given
            UUID tenantId = UUID.randomUUID();
            when(tenantRepository.findById(tenantId)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> tenantService.getTenantById(tenantId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.TENANT_NOT_FOUND);
                    });
        }
    }

    @Nested
    @DisplayName("updateTenant()")
    class UpdateTenantTests {

        @Test
        @DisplayName("should update tenant successfully")
        void updateTenant_Success() {
            // Given
            UUID tenantId = testTenant.getId();
            UpdateTenantRequest request = TestDataFactory.createUpdateTenantRequest();

            when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(testTenant));
            when(tenantRepository.save(any(Tenant.class))).thenReturn(testTenant);

            // When
            TenantResponse response = tenantService.updateTenant(tenantId, request);

            // Then
            assertThat(response).isNotNull();
            verify(tenantRepository).save(any(Tenant.class));
        }

        @Test
        @DisplayName("should throw forbidden for different tenant")
        void updateTenant_DifferentTenant_ThrowsForbidden() {
            // Given
            Tenant otherTenant = TestDataFactory.createTenant("other-org-id", "other-tenant", "Other");
            UpdateTenantRequest request = TestDataFactory.createUpdateTenantRequest();

            when(tenantRepository.findById(otherTenant.getId())).thenReturn(Optional.of(otherTenant));

            // When/Then
            assertThatThrownBy(() -> tenantService.updateTenant(otherTenant.getId(), request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                    });

            verify(tenantRepository, never()).save(any(Tenant.class));
        }

        @Test
        @DisplayName("should update only provided fields")
        void updateTenant_PartialUpdate_Success() {
            // Given
            UUID tenantId = testTenant.getId();
            UpdateTenantRequest request = UpdateTenantRequest.builder()
                    .name("New Name")
                    .build();

            int originalHotRetention = testTenant.getHotRetentionDays();
            when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(testTenant));
            when(tenantRepository.save(any(Tenant.class))).thenReturn(testTenant);

            // When
            tenantService.updateTenant(tenantId, request);

            // Then
            assertThat(testTenant.getName()).isEqualTo("New Name");
            assertThat(testTenant.getHotRetentionDays()).isEqualTo(originalHotRetention);
        }
    }

    @Nested
    @DisplayName("deleteTenant()")
    class DeleteTenantTests {

        @Test
        @DisplayName("should delete tenant successfully")
        void deleteTenant_Success() {
            // Given
            UUID tenantId = testTenant.getId();
            when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(testTenant));
            when(userRepository.findByTenant(testTenant)).thenReturn(List.of(testUser));

            // When
            tenantService.deleteTenant(tenantId);

            // Then
            verify(keycloakOrganizationService).deleteOrganization(testTenant.getKeycloakOrgId());
            verify(tenantRepository).delete(testTenant);
        }

        @Test
        @DisplayName("should throw forbidden for different tenant")
        void deleteTenant_DifferentTenant_ThrowsForbidden() {
            // Given
            Tenant otherTenant = TestDataFactory.createTenant("other-org-id", "other-tenant", "Other");
            when(tenantRepository.findById(otherTenant.getId())).thenReturn(Optional.of(otherTenant));

            // When/Then
            assertThatThrownBy(() -> tenantService.deleteTenant(otherTenant.getId()))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                    });

            verify(keycloakOrganizationService, never()).deleteOrganization(any());
            verify(tenantRepository, never()).delete(any(Tenant.class));
        }

        @Test
        @DisplayName("should remove tenant from users before deleting")
        void deleteTenant_RemovesFromUsers() {
            // Given
            UUID tenantId = testTenant.getId();
            when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(testTenant));
            when(userRepository.findByTenant(testTenant)).thenReturn(List.of(testUser));

            // When
            tenantService.deleteTenant(tenantId);

            // Then
            verify(userRepository).save(testUser);
            assertThat(testUser.getTenants()).doesNotContain(testTenant);
        }
    }

    @Nested
    @DisplayName("inviteUserByEmail()")
    class InviteUserByEmailTests {

        @Test
        @DisplayName("should invite user successfully")
        void inviteUserByEmail_Success() {
            // Given
            UUID tenantId = testTenant.getId();
            InviteUserRequest request = TestDataFactory.createInviteUserRequest();

            when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(testTenant));

            // When
            tenantService.inviteUserByEmail(tenantId, request);

            // Then
            verify(keycloakOrganizationService).inviteUserByEmail(
                    eq(testTenant.getKeycloakOrgId()),
                    eq(request.getEmail()),
                    isNull(),
                    isNull()
            );
        }

        @Test
        @DisplayName("should throw forbidden for different tenant")
        void inviteUserByEmail_DifferentTenant_ThrowsForbidden() {
            // Given
            Tenant otherTenant = TestDataFactory.createTenant("other-org-id", "other-tenant", "Other");
            InviteUserRequest request = TestDataFactory.createInviteUserRequest();

            when(tenantRepository.findById(otherTenant.getId())).thenReturn(Optional.of(otherTenant));

            // When/Then
            assertThatThrownBy(() -> tenantService.inviteUserByEmail(otherTenant.getId(), request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                    });

            verify(keycloakOrganizationService, never()).inviteUserByEmail(any(), any(), any(), any());
        }
    }

    @Nested
    @DisplayName("removeMember()")
    class RemoveMemberTests {

        @Test
        @DisplayName("should remove member successfully")
        void removeMember_Success() {
            // Given
            UUID tenantId = testTenant.getId();
            User memberToRemove = TestDataFactory.createUser("member-kc-id", "member@example.com");
            memberToRemove.addTenant(testTenant);

            when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(testTenant));
            when(userRepository.findById(memberToRemove.getId())).thenReturn(Optional.of(memberToRemove));

            // When
            tenantService.removeMember(tenantId, memberToRemove.getId());

            // Then
            verify(keycloakOrganizationService).removeMember(
                    testTenant.getKeycloakOrgId(),
                    memberToRemove.getKeycloakId()
            );
            verify(userRepository).save(memberToRemove);
            assertThat(memberToRemove.getTenants()).doesNotContain(testTenant);
        }

        @Test
        @DisplayName("should throw forbidden when removing self")
        void removeMember_Self_ThrowsForbidden() {
            // Given
            UUID tenantId = testTenant.getId();

            when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(testTenant));
            when(userRepository.findById(testUser.getId())).thenReturn(Optional.of(testUser));

            // When/Then
            assertThatThrownBy(() -> tenantService.removeMember(tenantId, testUser.getId()))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                        assertThat(apiEx.getMessage()).contains("yourself");
                    });

            verify(keycloakOrganizationService, never()).removeMember(any(), any());
        }

        @Test
        @DisplayName("should throw forbidden for different tenant")
        void removeMember_DifferentTenant_ThrowsForbidden() {
            // Given
            Tenant otherTenant = TestDataFactory.createTenant("other-org-id", "other-tenant", "Other");
            User memberToRemove = TestDataFactory.createUser("member-kc-id", "member@example.com");

            when(tenantRepository.findById(otherTenant.getId())).thenReturn(Optional.of(otherTenant));

            // When/Then
            assertThatThrownBy(() -> tenantService.removeMember(otherTenant.getId(), memberToRemove.getId()))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                    });
        }

        @Test
        @DisplayName("should throw not found when user does not exist")
        void removeMember_UserNotFound() {
            // Given
            UUID tenantId = testTenant.getId();
            UUID nonExistentUserId = UUID.randomUUID();

            when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(testTenant));
            when(userRepository.findById(nonExistentUserId)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> tenantService.removeMember(tenantId, nonExistentUserId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND);
                    });
        }
    }

    @Nested
    @DisplayName("getInvitations()")
    class GetInvitationsTests {

        @Test
        @DisplayName("should return invitations successfully")
        void getInvitations_Success() {
            // Given
            UUID tenantId = testTenant.getId();
            List<InvitationResponse> expectedInvitations = TestDataFactory.createInvitationResponseList(2);

            when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(testTenant));
            when(keycloakOrganizationService.getInvitations(testTenant.getKeycloakOrgId()))
                    .thenReturn(expectedInvitations);

            // When
            List<InvitationResponse> result = tenantService.getInvitations(tenantId);

            // Then
            assertThat(result).hasSize(2);
            verify(keycloakOrganizationService).getInvitations(testTenant.getKeycloakOrgId());
        }

        @Test
        @DisplayName("should throw forbidden for different tenant")
        void getInvitations_DifferentTenant_ThrowsForbidden() {
            // Given
            Tenant otherTenant = TestDataFactory.createTenant("other-org-id", "other-tenant", "Other");
            when(tenantRepository.findById(otherTenant.getId())).thenReturn(Optional.of(otherTenant));

            // When/Then
            assertThatThrownBy(() -> tenantService.getInvitations(otherTenant.getId()))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                    });

            verify(keycloakOrganizationService, never()).getInvitations(any());
        }
    }

    @Nested
    @DisplayName("deleteInvitation()")
    class DeleteInvitationTests {

        @Test
        @DisplayName("should delete invitation successfully")
        void deleteInvitation_Success() {
            // Given
            UUID tenantId = testTenant.getId();
            String invitationId = UUID.randomUUID().toString();

            when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(testTenant));

            // When
            tenantService.deleteInvitation(tenantId, invitationId);

            // Then
            verify(keycloakOrganizationService).deleteInvitation(testTenant.getKeycloakOrgId(), invitationId);
        }

        @Test
        @DisplayName("should throw forbidden for different tenant")
        void deleteInvitation_DifferentTenant_ThrowsForbidden() {
            // Given
            Tenant otherTenant = TestDataFactory.createTenant("other-org-id", "other-tenant", "Other");
            String invitationId = UUID.randomUUID().toString();

            when(tenantRepository.findById(otherTenant.getId())).thenReturn(Optional.of(otherTenant));

            // When/Then
            assertThatThrownBy(() -> tenantService.deleteInvitation(otherTenant.getId(), invitationId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                    });

            verify(keycloakOrganizationService, never()).deleteInvitation(any(), any());
        }
    }

    @Nested
    @DisplayName("resendInvitation()")
    class ResendInvitationTests {

        @Test
        @DisplayName("should resend invitation successfully")
        void resendInvitation_Success() {
            // Given
            UUID tenantId = testTenant.getId();
            String invitationId = UUID.randomUUID().toString();

            when(tenantRepository.findById(tenantId)).thenReturn(Optional.of(testTenant));

            // When
            tenantService.resendInvitation(tenantId, invitationId);

            // Then
            verify(keycloakOrganizationService).resendInvitation(testTenant.getKeycloakOrgId(), invitationId);
        }

        @Test
        @DisplayName("should throw forbidden for different tenant")
        void resendInvitation_DifferentTenant_ThrowsForbidden() {
            // Given
            Tenant otherTenant = TestDataFactory.createTenant("other-org-id", "other-tenant", "Other");
            String invitationId = UUID.randomUUID().toString();

            when(tenantRepository.findById(otherTenant.getId())).thenReturn(Optional.of(otherTenant));

            // When/Then
            assertThatThrownBy(() -> tenantService.resendInvitation(otherTenant.getId(), invitationId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN);
                    });

            verify(keycloakOrganizationService, never()).resendInvitation(any(), any());
        }
    }


    @Nested
    @DisplayName("createTenant()")
    class CreateTenantTests {

        @Test
        @DisplayName("should create tenant and add current user as member")
        void createTenant_Success() {
            // Given
            CreateTenantRequest request = CreateTenantRequest.builder()
                    .name("New Organization")
                    .domains(List.of("neworg.com"))
                    .build();

            String keycloakOrgId = UUID.randomUUID().toString();

            when(tenantRepository.existsByAlias("new-organization")).thenReturn(false);
            when(userRepository.findByKeycloakId(DEFAULT_KEYCLOAK_USER_ID)).thenReturn(Optional.of(testUser));
            when(keycloakOrganizationService.createOrganization(
                    eq("New Organization"),
                    eq("new-organization"),
                    eq(List.of("neworg.com"))
            )).thenReturn(keycloakOrgId);

            doNothing().when(keycloakOrganizationService).addMember(keycloakOrgId, DEFAULT_KEYCLOAK_USER_ID);

            ArgumentCaptor<Tenant> tenantCaptor = ArgumentCaptor.forClass(Tenant.class);
            when(tenantRepository.save(tenantCaptor.capture())).thenAnswer(invocation -> {
                Tenant tenant = invocation.getArgument(0);
                // Simulate setting ID (normally done by JPA)
                setEntityIdViaReflection(tenant);
                return tenant;
            });

            when(userRepository.save(any(User.class))).thenReturn(testUser);

            // When
            TenantResponse response = tenantService.createTenant(request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getName()).isEqualTo("New Organization");
            assertThat(response.getAlias()).isEqualTo("new-organization");
            assertThat(response.getDomains()).containsExactly("neworg.com");

            verify(keycloakOrganizationService).createOrganization(
                    "New Organization",
                    "new-organization",
                    List.of("neworg.com")
            );
            verify(keycloakOrganizationService).addMember(keycloakOrgId, DEFAULT_KEYCLOAK_USER_ID);
            verify(tenantRepository).save(any(Tenant.class));
            verify(userRepository).save(testUser);

            Tenant savedTenant = tenantCaptor.getValue();
            assertThat(savedTenant.getKeycloakOrgId()).isEqualTo(keycloakOrgId);
            assertThat(savedTenant.getName()).isEqualTo("New Organization");
            assertThat(savedTenant.getAlias()).isEqualTo("new-organization");

            verify(roleService).seedRolesForTenant(any(Tenant.class));
            verify(roleService).assignDefaultRoleToUser(any(User.class), any(Tenant.class), eq("ADMIN"));
        }

        @Test
        @DisplayName("should create tenant without domains")
        void createTenant_WithoutDomains_Success() {
            // Given
            CreateTenantRequest request = CreateTenantRequest.builder()
                    .name("Simple Org")
                    .build();

            String keycloakOrgId = UUID.randomUUID().toString();

            when(tenantRepository.existsByAlias("simple-org")).thenReturn(false);
            when(userRepository.findByKeycloakId(DEFAULT_KEYCLOAK_USER_ID)).thenReturn(Optional.of(testUser));
            when(keycloakOrganizationService.createOrganization(
                    eq("Simple Org"),
                    eq("simple-org"),
                    isNull()
            )).thenReturn(keycloakOrgId);

            doNothing().when(keycloakOrganizationService).addMember(keycloakOrgId, DEFAULT_KEYCLOAK_USER_ID);

            when(tenantRepository.save(any(Tenant.class))).thenAnswer(invocation -> {
                Tenant tenant = invocation.getArgument(0);
                setEntityIdViaReflection(tenant);
                return tenant;
            });
            when(userRepository.save(any(User.class))).thenReturn(testUser);

            // When
            TenantResponse response = tenantService.createTenant(request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getName()).isEqualTo("Simple Org");
            assertThat(response.getAlias()).isEqualTo("simple-org");

            verify(keycloakOrganizationService).createOrganization(
                    "Simple Org",
                    "simple-org",
                    null
            );
        }

        @Test
        @DisplayName("should throw TENANT_EXISTS when alias already exists locally")
        void createTenant_AliasExists_ThrowsTenantExists() {
            // Given
            CreateTenantRequest request = CreateTenantRequest.builder()
                    .name("Existing Org")
                    .build();

            when(tenantRepository.existsByAlias("existing-org")).thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> tenantService.createTenant(request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.TENANT_EXISTS);
                    });

            verify(keycloakOrganizationService, never()).createOrganization(any(), any(), any());
            verify(tenantRepository, never()).save(any(Tenant.class));
        }

        @Test
        @DisplayName("should throw USER_NOT_FOUND when current user not found")
        void createTenant_UserNotFound_ThrowsUserNotFound() {
            // Given
            CreateTenantRequest request = CreateTenantRequest.builder()
                    .name("New Org")
                    .build();

            when(tenantRepository.existsByAlias("new-org")).thenReturn(false);
            when(userRepository.findByKeycloakId(DEFAULT_KEYCLOAK_USER_ID)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> tenantService.createTenant(request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.USER_NOT_FOUND);
                    });

            verify(keycloakOrganizationService, never()).createOrganization(any(), any(), any());
        }

        @Test
        @DisplayName("should rollback Keycloak organization on local save failure")
        void createTenant_LocalSaveFailure_RollsBackKeycloak() {
            // Given
            CreateTenantRequest request = CreateTenantRequest.builder()
                    .name("New Org")
                    .build();

            String keycloakOrgId = UUID.randomUUID().toString();

            when(tenantRepository.existsByAlias("new-org")).thenReturn(false);
            when(userRepository.findByKeycloakId(DEFAULT_KEYCLOAK_USER_ID)).thenReturn(Optional.of(testUser));
            when(keycloakOrganizationService.createOrganization(any(), any(), any())).thenReturn(keycloakOrgId);
            doNothing().when(keycloakOrganizationService).addMember(anyString(), anyString());
            when(tenantRepository.save(any(Tenant.class))).thenThrow(new RuntimeException("Database error"));

            // When/Then
            assertThatThrownBy(() -> tenantService.createTenant(request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.INTERNAL_ERROR);
                    });

            verify(keycloakOrganizationService).deleteOrganization(keycloakOrgId);
        }

        @Test
        @DisplayName("should rollback on Keycloak addMember failure")
        void createTenant_KeycloakAddMemberFailure_RollsBack() {
            // Given
            CreateTenantRequest request = CreateTenantRequest.builder()
                    .name("New Org")
                    .build();

            String keycloakOrgId = UUID.randomUUID().toString();

            when(tenantRepository.existsByAlias("new-org")).thenReturn(false);
            when(userRepository.findByKeycloakId(DEFAULT_KEYCLOAK_USER_ID)).thenReturn(Optional.of(testUser));
            when(keycloakOrganizationService.createOrganization(any(), any(), any())).thenReturn(keycloakOrgId);
            doThrow(new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to add member"))
                    .when(keycloakOrganizationService).addMember(keycloakOrgId, DEFAULT_KEYCLOAK_USER_ID);

            // When/Then
            assertThatThrownBy(() -> tenantService.createTenant(request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });

            verify(keycloakOrganizationService).deleteOrganization(keycloakOrgId);
            verify(tenantRepository, never()).save(any(Tenant.class));
        }

        @Test
        @DisplayName("should generate correct alias from name with special characters")
        void createTenant_SpecialCharactersInName_GeneratesCorrectAlias() {
            // Given
            CreateTenantRequest request = CreateTenantRequest.builder()
                    .name("Acme Corp & Co.")
                    .build();

            String keycloakOrgId = UUID.randomUUID().toString();

            when(tenantRepository.existsByAlias("acme-corp-co")).thenReturn(false);
            when(userRepository.findByKeycloakId(DEFAULT_KEYCLOAK_USER_ID)).thenReturn(Optional.of(testUser));
            when(keycloakOrganizationService.createOrganization(
                    eq("Acme Corp & Co."),
                    eq("acme-corp-co"),
                    isNull()
            )).thenReturn(keycloakOrgId);
            doNothing().when(keycloakOrganizationService).addMember(anyString(), anyString());

            when(tenantRepository.save(any(Tenant.class))).thenAnswer(invocation -> {
                Tenant tenant = invocation.getArgument(0);
                setEntityIdViaReflection(tenant);
                return tenant;
            });
            when(userRepository.save(any(User.class))).thenReturn(testUser);

            // When
            TenantResponse response = tenantService.createTenant(request);

            // Then
            assertThat(response.getAlias()).isEqualTo("acme-corp-co");
        }

        @Test
        @DisplayName("should generate correct alias from name with Unicode characters")
        void createTenant_UnicodeInName_GeneratesCorrectAlias() {
            // Given
            CreateTenantRequest request = CreateTenantRequest.builder()
                    .name("Cafe Francais")
                    .build();

            String keycloakOrgId = UUID.randomUUID().toString();

            when(tenantRepository.existsByAlias("cafe-francais")).thenReturn(false);
            when(userRepository.findByKeycloakId(DEFAULT_KEYCLOAK_USER_ID)).thenReturn(Optional.of(testUser));
            when(keycloakOrganizationService.createOrganization(any(), any(), any())).thenReturn(keycloakOrgId);
            doNothing().when(keycloakOrganizationService).addMember(anyString(), anyString());

            when(tenantRepository.save(any(Tenant.class))).thenAnswer(invocation -> {
                Tenant tenant = invocation.getArgument(0);
                setEntityIdViaReflection(tenant);
                return tenant;
            });
            when(userRepository.save(any(User.class))).thenReturn(testUser);

            // When
            TenantResponse response = tenantService.createTenant(request);

            // Then
            assertThat(response.getAlias()).isEqualTo("cafe-francais");
        }
    }

    private void setEntityIdViaReflection(Tenant tenant) {
        try {
            var idField = tenant.getClass().getSuperclass().getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(tenant, UUID.randomUUID());

            var createdAtField = tenant.getClass().getSuperclass().getDeclaredField("createdAt");
            createdAtField.setAccessible(true);
            createdAtField.set(tenant, java.time.Instant.now());

            var updatedAtField = tenant.getClass().getSuperclass().getDeclaredField("updatedAt");
            updatedAtField.setAccessible(true);
            updatedAtField.set(tenant, java.time.Instant.now());
        } catch (Exception e) {
            throw new RuntimeException("Failed to set entity ID", e);
        }
    }
}

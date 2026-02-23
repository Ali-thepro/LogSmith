package com.logsmith.core.unit.service;

import com.logsmith.core.dto.response.InvitationResponse;
import com.logsmith.core.dto.response.InvitationStatus;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.service.keycloak.KeycloakOrganizationService;
import com.logsmith.core.unit.base.BaseUnitTest;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.*;
import org.keycloak.representations.idm.OrganizationInvitationRepresentation;
import org.keycloak.representations.idm.OrganizationRepresentation;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@DisplayName("KeycloakOrganizationService Tests")
class KeycloakOrganizationServiceTest extends BaseUnitTest {

    @Mock
    private Keycloak keycloakAdminClient;

    @Mock
    private RealmResource realmResource;

    @Mock
    private OrganizationsResource organizationsResource;

    @Mock
    private OrganizationResource organizationResource;

    @Mock
    private OrganizationMembersResource membersResource;

    @Mock
    private OrganizationMemberResource memberResource;

    @Mock
    private OrganizationInvitationsResource invitationsResource;

    @Mock
    private Response response;

    private KeycloakOrganizationService keycloakOrganizationService;

    private static final String REALM = "logsmith";

    @BeforeEach
    void setUp() {
        keycloakOrganizationService = new KeycloakOrganizationService(keycloakAdminClient, REALM);
        when(keycloakAdminClient.realm(REALM)).thenReturn(realmResource);
        when(realmResource.organizations()).thenReturn(organizationsResource);
    }

    @Nested
    @DisplayName("createOrganization()")
    class CreateOrganizationTests {

        @Test
        @DisplayName("should create organization successfully")
        void createOrganization_Success() {
            // Given
            String name = "Test Org";
            String alias = "test-org";
            String orgId = "org-123";
            List<String> domains = List.of("example.com");

            when(organizationsResource.search(alias, true, 0, 1)).thenReturn(Collections.emptyList());
            when(organizationsResource.create(any(OrganizationRepresentation.class))).thenReturn(response);
            when(response.getStatus()).thenReturn(201);
            when(response.getHeaderString("Location")).thenReturn("http://localhost/orgs/" + orgId);

            // When
            String result = keycloakOrganizationService.createOrganization(name, alias, domains);

            // Then
            assertThat(result).isEqualTo(orgId);

            ArgumentCaptor<OrganizationRepresentation> orgCaptor = ArgumentCaptor.forClass(OrganizationRepresentation.class);
            verify(organizationsResource).create(orgCaptor.capture());
            OrganizationRepresentation createdOrg = orgCaptor.getValue();
            assertThat(createdOrg.getName()).isEqualTo(name);
            assertThat(createdOrg.getAlias()).isEqualTo(alias);
        }

        @Test
        @DisplayName("should throw exception when organization already exists")
        void createOrganization_Exists_ThrowsException() {
            // Given
            String alias = "existing-org";
            OrganizationRepresentation existingOrg = new OrganizationRepresentation();
            existingOrg.setAlias(alias);

            when(organizationsResource.search(alias, true, 0, 1)).thenReturn(List.of(existingOrg));

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.createOrganization("Name", alias, null))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.TENANT_EXISTS);
                    });

            verify(organizationsResource, never()).create(any(OrganizationRepresentation.class));
        }

        @Test
        @DisplayName("should throw exception on 409 conflict response")
        void createOrganization_ConflictResponse_ThrowsException() {
            // Given
            String alias = "test-org";

            when(organizationsResource.search(alias, true, 0, 1)).thenReturn(Collections.emptyList());
            when(organizationsResource.create(any(OrganizationRepresentation.class))).thenReturn(response);
            when(response.getStatus()).thenReturn(409);

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.createOrganization("Name", alias, null))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.TENANT_EXISTS);
                    });
        }

        @Test
        @DisplayName("should throw exception on error response")
        void createOrganization_ErrorResponse_ThrowsException() {
            // Given
            String alias = "test-org";

            when(organizationsResource.search(alias, true, 0, 1)).thenReturn(Collections.emptyList());
            when(organizationsResource.create(any(OrganizationRepresentation.class))).thenReturn(response);
            when(response.getStatus()).thenReturn(500);
            when(response.readEntity(String.class)).thenReturn("Internal error");

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.createOrganization("Name", alias, null))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });
        }

        @Test
        @DisplayName("should create organization without domains")
        void createOrganization_NoDomains_Success() {
            // Given
            String alias = "test-org";
            String orgId = "org-123";

            when(organizationsResource.search(alias, true, 0, 1)).thenReturn(Collections.emptyList());
            when(organizationsResource.create(any(OrganizationRepresentation.class))).thenReturn(response);
            when(response.getStatus()).thenReturn(201);
            when(response.getHeaderString("Location")).thenReturn("http://localhost/orgs/" + orgId);

            // When
            String result = keycloakOrganizationService.createOrganization("Name", alias, null);

            // Then
            assertThat(result).isEqualTo(orgId);
        }

        @Test
        @DisplayName("should skip blank domains")
        void createOrganization_BlankDomains_Skipped() {
            // Given
            String alias = "test-org";
            String orgId = "org-123";
            List<String> domains = List.of("valid.com", "", "  ");

            when(organizationsResource.search(alias, true, 0, 1)).thenReturn(Collections.emptyList());
            when(organizationsResource.create(any(OrganizationRepresentation.class))).thenReturn(response);
            when(response.getStatus()).thenReturn(201);
            when(response.getHeaderString("Location")).thenReturn("http://localhost/orgs/" + orgId);

            // When
            keycloakOrganizationService.createOrganization("Name", alias, domains);

            // Then
            ArgumentCaptor<OrganizationRepresentation> orgCaptor = ArgumentCaptor.forClass(OrganizationRepresentation.class);
            verify(organizationsResource).create(orgCaptor.capture());
            OrganizationRepresentation createdOrg = orgCaptor.getValue();
            // Only one domain should be added (valid.com)
            assertThat(createdOrg.getDomains()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("addMember()")
    class AddMemberTests {

        @Test
        @DisplayName("should add member successfully with 204 status")
        void addMember_Success_204() {
            // Given
            String orgId = "org-123";
            String userId = "user-456";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(204);

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.members()).thenReturn(membersResource);
            when(membersResource.addMember(userId)).thenReturn(response);

            // When
            keycloakOrganizationService.addMember(orgId, userId);

            // Then
            verify(membersResource).addMember(userId);
        }

        @Test
        @DisplayName("should add member successfully with 201 status")
        void addMember_Success_201() {
            // Given
            String orgId = "org-123";
            String userId = "user-456";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(201);

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.members()).thenReturn(membersResource);
            when(membersResource.addMember(userId)).thenReturn(response);

            // When
            keycloakOrganizationService.addMember(orgId, userId);

            // Then
            verify(membersResource).addMember(userId);
        }

        @Test
        @DisplayName("should throw MEMBER_ALREADY_EXISTS on 409 conflict")
        void addMember_Conflict_ThrowsMemberAlreadyExists() {
            // Given
            String orgId = "org-123";
            String userId = "user-456";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(409);

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.members()).thenReturn(membersResource);
            when(membersResource.addMember(userId)).thenReturn(response);

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.addMember(orgId, userId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.MEMBER_ALREADY_EXISTS);
                    });
        }

        @Test
        @DisplayName("should throw VALIDATION_ERROR on 400 bad request")
        void addMember_BadRequest_ThrowsValidationError() {
            // Given
            String orgId = "org-123";
            String userId = "user-456";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(400);
            when(response.readEntity(String.class)).thenReturn("Invalid request");

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.members()).thenReturn(membersResource);
            when(membersResource.addMember(userId)).thenReturn(response);

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.addMember(orgId, userId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_ERROR);
                    });
        }

        @Test
        @DisplayName("should throw KEYCLOAK_ERROR on other status codes")
        void addMember_OtherError_ThrowsKeycloakError() {
            // Given
            String orgId = "org-123";
            String userId = "user-456";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(500);
            when(response.readEntity(String.class)).thenReturn("Server error");

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.members()).thenReturn(membersResource);
            when(membersResource.addMember(userId)).thenReturn(response);

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.addMember(orgId, userId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });
        }

        @Test
        @DisplayName("should throw exception on runtime failure")
        void addMember_RuntimeFailure_ThrowsException() {
            // Given
            String orgId = "org-123";
            String userId = "user-456";

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.members()).thenReturn(membersResource);
            doThrow(new RuntimeException("Failed to add"))
                    .when(membersResource).addMember(userId);

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.addMember(orgId, userId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });
        }
    }

    @Nested
    @DisplayName("removeMember()")
    class RemoveMemberTests {

        @Test
        @DisplayName("should remove member successfully")
        void removeMember_Success() {
            // Given
            String orgId = "org-123";
            String userId = "user-456";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(204);

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.members()).thenReturn(membersResource);
            when(membersResource.member(userId)).thenReturn(memberResource);
            when(memberResource.delete()).thenReturn(response);

            // When
            keycloakOrganizationService.removeMember(orgId, userId);

            // Then
            verify(memberResource).delete();
        }

        @Test
        @DisplayName("should throw VALIDATION_ERROR on 400 bad request")
        void removeMember_BadRequest_ThrowsValidationError() {
            // Given
            String orgId = "org-123";
            String userId = "user-456";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(400);
            when(response.readEntity(String.class)).thenReturn("Invalid request");

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.members()).thenReturn(membersResource);
            when(membersResource.member(userId)).thenReturn(memberResource);
            when(memberResource.delete()).thenReturn(response);

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.removeMember(orgId, userId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_ERROR);
                    });
        }

        @Test
        @DisplayName("should throw KEYCLOAK_ERROR on other status codes")
        void removeMember_OtherError_ThrowsKeycloakError() {
            // Given
            String orgId = "org-123";
            String userId = "user-456";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(500);
            when(response.readEntity(String.class)).thenReturn("Server error");

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.members()).thenReturn(membersResource);
            when(membersResource.member(userId)).thenReturn(memberResource);
            when(memberResource.delete()).thenReturn(response);

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.removeMember(orgId, userId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });
        }

        @Test
        @DisplayName("should throw exception on runtime failure")
        void removeMember_RuntimeFailure_ThrowsException() {
            // Given
            String orgId = "org-123";
            String userId = "user-456";

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.members()).thenReturn(membersResource);
            when(membersResource.member(userId)).thenReturn(memberResource);
            doThrow(new RuntimeException("Failed to remove"))
                    .when(memberResource).delete();

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.removeMember(orgId, userId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });
        }
    }

    @Nested
    @DisplayName("inviteUserByEmail()")
    class InviteUserByEmailTests {

        @Test
        @DisplayName("should invite user successfully")
        void inviteUserByEmail_Success() {
            // Given
            String orgId = "org-123";
            String email = "invite@example.com";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(204);

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.members()).thenReturn(membersResource);
            when(membersResource.inviteUser(email, null, null)).thenReturn(response);

            // When
            keycloakOrganizationService.inviteUserByEmail(orgId, email, null, null);

            // Then
            verify(membersResource).inviteUser(email, null, null);
        }

        @Test
        @DisplayName("should throw INVITATION_ALREADY_EXISTS on 409 conflict")
        void inviteUserByEmail_Conflict_ThrowsInvitationAlreadyExists() {
            // Given
            String orgId = "org-123";
            String email = "invite@example.com";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(409);

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.members()).thenReturn(membersResource);
            when(membersResource.inviteUser(email, null, null)).thenReturn(response);

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.inviteUserByEmail(orgId, email, null, null))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.INVITATION_ALREADY_EXISTS);
                    });
        }

        @Test
        @DisplayName("should throw VALIDATION_ERROR on 400 bad request")
        void inviteUserByEmail_BadRequest_ThrowsValidationError() {
            // Given
            String orgId = "org-123";
            String email = "invite@example.com";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(400);
            when(response.readEntity(String.class)).thenReturn("Invalid email");

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.members()).thenReturn(membersResource);
            when(membersResource.inviteUser(email, null, null)).thenReturn(response);

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.inviteUserByEmail(orgId, email, null, null))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_ERROR);
                    });
        }

        @Test
        @DisplayName("should throw KEYCLOAK_ERROR on 500+ server error")
        void inviteUserByEmail_ServerError_ThrowsKeycloakError() {
            // Given
            String orgId = "org-123";
            String email = "invite@example.com";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(500);
            when(response.readEntity(String.class)).thenReturn("Server error");

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.members()).thenReturn(membersResource);
            when(membersResource.inviteUser(email, null, null)).thenReturn(response);

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.inviteUserByEmail(orgId, email, null, null))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });
        }

        @Test
        @DisplayName("should throw KEYCLOAK_ERROR on other status codes")
        void inviteUserByEmail_OtherError_ThrowsKeycloakError() {
            // Given
            String orgId = "org-123";
            String email = "invite@example.com";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(403);
            when(response.readEntity(String.class)).thenReturn("Forbidden");

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.members()).thenReturn(membersResource);
            when(membersResource.inviteUser(email, null, null)).thenReturn(response);

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.inviteUserByEmail(orgId, email, null, null))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });
        }

        @Test
        @DisplayName("should throw exception on runtime failure")
        void inviteUserByEmail_RuntimeFailure_ThrowsException() {
            // Given
            String orgId = "org-123";
            String email = "invite@example.com";

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.members()).thenReturn(membersResource);
            doThrow(new RuntimeException("Email service failed"))
                    .when(membersResource).inviteUser(anyString(), any(), any());

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.inviteUserByEmail(orgId, email, null, null))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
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
            String orgId = "org-123";

            OrganizationInvitationRepresentation inv1 = new OrganizationInvitationRepresentation();
            inv1.setId("inv-1");
            inv1.setEmail("user1@example.com");
            inv1.setFirstName("User");
            inv1.setLastName("One");
            inv1.setSentDate(1704067200); // Unix timestamp in seconds
            inv1.setExpiresAt(1704672000);
            inv1.setStatus(OrganizationInvitationRepresentation.Status.PENDING);
            inv1.setInviteLink("http://invite/1");

            OrganizationInvitationRepresentation inv2 = new OrganizationInvitationRepresentation();
            inv2.setId("inv-2");
            inv2.setEmail("user2@example.com");
            inv2.setStatus(OrganizationInvitationRepresentation.Status.EXPIRED);

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.invitations()).thenReturn(invitationsResource);
            when(invitationsResource.list()).thenReturn(List.of(inv1, inv2));

            // When
            List<InvitationResponse> result = keycloakOrganizationService.getInvitations(orgId);

            // Then
            assertThat(result).hasSize(2);
            assertThat(result.get(0).getId()).isEqualTo("inv-1");
            assertThat(result.get(0).getEmail()).isEqualTo("user1@example.com");
            assertThat(result.get(0).getStatus()).isEqualTo(InvitationStatus.PENDING);
            assertThat(result.get(1).getStatus()).isEqualTo(InvitationStatus.EXPIRED);
        }

        @Test
        @DisplayName("should return empty list when no invitations")
        void getInvitations_Empty_ReturnsEmptyList() {
            // Given
            String orgId = "org-123";

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.invitations()).thenReturn(invitationsResource);
            when(invitationsResource.list()).thenReturn(Collections.emptyList());

            // When
            List<InvitationResponse> result = keycloakOrganizationService.getInvitations(orgId);

            // Then
            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("should throw TENANT_NOT_FOUND on NotFoundException")
        void getInvitations_NotFound_ThrowsTenantNotFound() {
            // Given
            String orgId = "org-123";

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.invitations()).thenReturn(invitationsResource);
            when(invitationsResource.list()).thenThrow(new NotFoundException("Org not found"));

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.getInvitations(orgId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.TENANT_NOT_FOUND);
                    });
        }

        @Test
        @DisplayName("should throw KEYCLOAK_ERROR on other exceptions")
        void getInvitations_OtherError_ThrowsKeycloakError() {
            // Given
            String orgId = "org-123";

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.invitations()).thenReturn(invitationsResource);
            when(invitationsResource.list()).thenThrow(new RuntimeException("Connection failed"));

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.getInvitations(orgId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });
        }

        @Test
        @DisplayName("should handle zero timestamps correctly")
        void getInvitations_ZeroTimestamps_ReturnsNullDates() {
            // Given
            String orgId = "org-123";

            OrganizationInvitationRepresentation inv = new OrganizationInvitationRepresentation();
            inv.setId("inv-1");
            inv.setEmail("user@example.com");
            inv.setSentDate(0);
            inv.setExpiresAt(0);
            inv.setStatus(OrganizationInvitationRepresentation.Status.PENDING);

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.invitations()).thenReturn(invitationsResource);
            when(invitationsResource.list()).thenReturn(List.of(inv));

            // When
            List<InvitationResponse> result = keycloakOrganizationService.getInvitations(orgId);

            // Then
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getSentDate()).isNull();
            assertThat(result.get(0).getExpiresAt()).isNull();
        }

        @Test
        @DisplayName("should handle null status correctly")
        void getInvitations_NullStatus_ReturnsPending() {
            // Given
            String orgId = "org-123";

            OrganizationInvitationRepresentation inv = new OrganizationInvitationRepresentation();
            inv.setId("inv-1");
            inv.setEmail("user@example.com");
            inv.setStatus(null);

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.invitations()).thenReturn(invitationsResource);
            when(invitationsResource.list()).thenReturn(List.of(inv));

            // When
            List<InvitationResponse> result = keycloakOrganizationService.getInvitations(orgId);

            // Then
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getStatus()).isEqualTo(InvitationStatus.PENDING);
        }
    }

    @Nested
    @DisplayName("deleteInvitation()")
    class DeleteInvitationTests {

        @Test
        @DisplayName("should delete invitation successfully")
        void deleteInvitation_Success() {
            // Given
            String orgId = "org-123";
            String invitationId = "inv-456";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(204);

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.invitations()).thenReturn(invitationsResource);
            when(invitationsResource.delete(invitationId)).thenReturn(response);

            // When
            keycloakOrganizationService.deleteInvitation(orgId, invitationId);

            // Then
            verify(invitationsResource).delete(invitationId);
        }

        @Test
        @DisplayName("should throw INVITATION_NOT_FOUND on 404")
        void deleteInvitation_NotFound_ThrowsInvitationNotFound() {
            // Given
            String orgId = "org-123";
            String invitationId = "inv-456";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(404);

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.invitations()).thenReturn(invitationsResource);
            when(invitationsResource.delete(invitationId)).thenReturn(response);

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.deleteInvitation(orgId, invitationId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.INVITATION_NOT_FOUND);
                    });
        }

        @Test
        @DisplayName("should throw KEYCLOAK_ERROR on other status codes")
        void deleteInvitation_OtherError_ThrowsKeycloakError() {
            // Given
            String orgId = "org-123";
            String invitationId = "inv-456";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(500);
            when(response.readEntity(String.class)).thenReturn("Server error");

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.invitations()).thenReturn(invitationsResource);
            when(invitationsResource.delete(invitationId)).thenReturn(response);

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.deleteInvitation(orgId, invitationId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });
        }

        @Test
        @DisplayName("should throw KEYCLOAK_ERROR on runtime exception")
        void deleteInvitation_RuntimeException_ThrowsKeycloakError() {
            // Given
            String orgId = "org-123";
            String invitationId = "inv-456";

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.invitations()).thenReturn(invitationsResource);
            when(invitationsResource.delete(invitationId)).thenThrow(new RuntimeException("Connection failed"));

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.deleteInvitation(orgId, invitationId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });
        }
    }

    @Nested
    @DisplayName("resendInvitation()")
    class ResendInvitationTests {

        @Test
        @DisplayName("should resend invitation successfully")
        void resendInvitation_Success() {
            // Given
            String orgId = "org-123";
            String invitationId = "inv-456";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(204);

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.invitations()).thenReturn(invitationsResource);
            when(invitationsResource.resend(invitationId)).thenReturn(response);

            // When
            keycloakOrganizationService.resendInvitation(orgId, invitationId);

            // Then
            verify(invitationsResource).resend(invitationId);
        }

        @Test
        @DisplayName("should throw INVITATION_NOT_FOUND on 404")
        void resendInvitation_NotFound_ThrowsInvitationNotFound() {
            // Given
            String orgId = "org-123";
            String invitationId = "inv-456";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(404);

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.invitations()).thenReturn(invitationsResource);
            when(invitationsResource.resend(invitationId)).thenReturn(response);

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.resendInvitation(orgId, invitationId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.INVITATION_NOT_FOUND);
                    });
        }

        @Test
        @DisplayName("should throw KEYCLOAK_ERROR on other status codes")
        void resendInvitation_OtherError_ThrowsKeycloakError() {
            // Given
            String orgId = "org-123";
            String invitationId = "inv-456";

            Response response = mock(Response.class);
            when(response.getStatus()).thenReturn(500);
            when(response.readEntity(String.class)).thenReturn("Server error");

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.invitations()).thenReturn(invitationsResource);
            when(invitationsResource.resend(invitationId)).thenReturn(response);

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.resendInvitation(orgId, invitationId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });
        }

        @Test
        @DisplayName("should throw KEYCLOAK_ERROR on runtime exception")
        void resendInvitation_RuntimeException_ThrowsKeycloakError() {
            // Given
            String orgId = "org-123";
            String invitationId = "inv-456";

            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            when(organizationResource.invitations()).thenReturn(invitationsResource);
            when(invitationsResource.resend(invitationId)).thenThrow(new RuntimeException("Connection failed"));

            // When/Then
            assertThatThrownBy(() -> keycloakOrganizationService.resendInvitation(orgId, invitationId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.KEYCLOAK_ERROR);
                    });
        }
    }

    @Nested
    @DisplayName("deleteOrganization()")
    class DeleteOrganizationTests {

        @Test
        @DisplayName("should delete organization successfully")
        void deleteOrganization_Success() {
            // Given
            String orgId = "org-123";
            when(organizationsResource.get(orgId)).thenReturn(organizationResource);

            // When
            keycloakOrganizationService.deleteOrganization(orgId);

            // Then
            verify(organizationResource).delete();
        }

        @Test
        @DisplayName("should handle deletion failure gracefully")
        void deleteOrganization_Failure_NoException() {
            // Given
            String orgId = "org-123";
            when(organizationsResource.get(orgId)).thenReturn(organizationResource);
            doThrow(new RuntimeException("Not found"))
                    .when(organizationResource).delete();

            // When/Then - should not throw
            keycloakOrganizationService.deleteOrganization(orgId);

            verify(organizationResource).delete();
        }
    }
}

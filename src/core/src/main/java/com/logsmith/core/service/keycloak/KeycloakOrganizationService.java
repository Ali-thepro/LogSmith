package com.logsmith.core.service.keycloak;

import com.logsmith.core.dto.response.InvitationResponse;
import com.logsmith.core.dto.response.InvitationStatus;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.OrganizationsResource;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.representations.idm.OrganizationDomainRepresentation;
import org.keycloak.representations.idm.OrganizationInvitationRepresentation;
import org.keycloak.representations.idm.OrganizationRepresentation;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
public class KeycloakOrganizationService {

    private final Keycloak keycloakAdminClient;
    private final String realm;

    public KeycloakOrganizationService(Keycloak keycloakAdminClient, @Qualifier("keycloakRealm") String realm) {
        this.keycloakAdminClient = keycloakAdminClient;
        this.realm = realm;
    }

    public String createOrganization(String name, String alias, List<String> domains) {
        try {
            RealmResource realmResource = keycloakAdminClient.realm(realm);
            OrganizationsResource orgsResource = realmResource.organizations();

            List<OrganizationRepresentation> existing = orgsResource.search(alias, true, 0, 1);
            if (!existing.isEmpty()) {
                throw new ApiException(ErrorCode.TENANT_EXISTS, "Tenant already exists: " + alias);
            }

            OrganizationRepresentation org = new OrganizationRepresentation();
            org.setName(name);
            org.setAlias(alias);
            org.setEnabled(true);

            if (domains != null && !domains.isEmpty()) {
                for (String domain : domains) {
                    if (domain != null && !domain.isBlank()) {
                        OrganizationDomainRepresentation domainRep = new OrganizationDomainRepresentation();
                        domainRep.setName(domain.trim().toLowerCase());
                        domainRep.setVerified(true);
                        org.addDomain(domainRep);
                    }
                }
            }

            try (Response response = orgsResource.create(org)) {
                if (response.getStatus() == HttpStatus.CREATED.value()) {
                    String location = response.getHeaderString("Location");
                    String orgId = location.substring(location.lastIndexOf("/") + 1);
                    log.info("Created Keycloak organization: {} with domains: {}", name, domains);
                    return orgId;
                } else if (response.getStatus() == HttpStatus.CONFLICT.value()) {
                    throw new ApiException(ErrorCode.TENANT_EXISTS, "Tenant already exists: " + name);
                } else {
                    String error = response.readEntity(String.class);
                    log.error("Failed to create org: status={}, error={}", response.getStatus(), error);
                    throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to create organization");
                }
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Keycloak organization creation failed: {}", name, e);
            throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to create organization");
        }
    }

    public void addMember(String orgId, String userId) {
        try {
            RealmResource realmResource = keycloakAdminClient.realm(realm);
            try (Response response = realmResource.organizations().get(orgId).members().addMember(userId)) {
                if (response.getStatus() == HttpStatus.CREATED.value() || response.getStatus() == HttpStatus.NO_CONTENT.value()) {
                    log.info("Added user {} to organization {}", userId, orgId);
                } else if (response.getStatus() == HttpStatus.CONFLICT.value()) {
                    throw new ApiException(ErrorCode.MEMBER_ALREADY_EXISTS, "User is already a member of this organization");
                } else if (response.getStatus() == HttpStatus.BAD_REQUEST.value()) {
                    String error = response.readEntity(String.class);
                    log.error("Failed to add member: orgId={}, userId={}, error={}", orgId, userId, error);
                    throw new ApiException(ErrorCode.VALIDATION_ERROR, "Invalid request to add member");
                } else {
                    String error = response.readEntity(String.class);
                    log.error("Failed to add member: orgId={}, userId={}, status={}, error={}",
                            orgId, userId, response.getStatus(), error);
                    throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to add member to organization");
                }
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to add member: orgId={}, userId={}", orgId, userId, e);
            throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to add member to organization");
        }
    }

    public void removeMember(String orgId, String userId) {
        try {
            RealmResource realmResource = keycloakAdminClient.realm(realm);
            try (Response response = realmResource.organizations().get(orgId).members().member(userId).delete()) {
                if (response.getStatus() == HttpStatus.NO_CONTENT.value()) {
                    log.info("Removed user {} from organization {}", userId, orgId);
                } else if (response.getStatus() == HttpStatus.BAD_REQUEST.value()) {
                    String error = response.readEntity(String.class);
                    log.error("Failed to remove member: orgId={}, userId={}, error={}", orgId, userId, error);
                    throw new ApiException(ErrorCode.VALIDATION_ERROR, "Invalid request to remove member");
                } else {
                    String error = response.readEntity(String.class);
                    log.error("Failed to remove member: orgId={}, userId={}, status={}, error={}",
                            orgId, userId, response.getStatus(), error);
                    throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to remove member");
                }
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to remove member: orgId={}, userId={}", orgId, userId, e);
            throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to remove member");
        }
    }

    public void inviteUserByEmail(String orgId, String email, String firstName, String lastName) {
        try {
            RealmResource realmResource = keycloakAdminClient.realm(realm);
            try (Response response = realmResource.organizations().get(orgId).members()
                    .inviteUser(email, firstName, lastName)) {
                if (response.getStatus() == HttpStatus.NO_CONTENT.value()) {
                    log.info("Invitation sent to {} for organization {}", email, orgId);
                } else if (response.getStatus() == HttpStatus.CONFLICT.value()) {
                    throw new ApiException(ErrorCode.INVITATION_ALREADY_EXISTS, "Invitation already sent to this email");
                } else if (response.getStatus() == HttpStatus.BAD_REQUEST.value()) {
                    String error = response.readEntity(String.class);
                    log.error("Failed to invite member: orgId={}, email={}, error={}", orgId, email, error);
                    throw new ApiException(ErrorCode.VALIDATION_ERROR, "Invalid request to invite user");
                } else if (response.getStatus() >= 500) {
                    String error = response.readEntity(String.class);
                    log.error("Server error while inviting member: orgId={}, email={}, status={}, error={}",
                            orgId, email, response.getStatus(), error);
                    throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to send invitation");
                } else {
                    String error = response.readEntity(String.class);
                    log.error("Failed to invite member: orgId={}, email={}, status={}, error={}",
                            orgId, email, response.getStatus(), error);
                    throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to send invitation");
                }
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to invite member: orgId={}, email={}", orgId, email, e);
            throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to send invitation");
        }
    }

    public List<InvitationResponse> getInvitations(String orgId) {
        try {
            RealmResource realmResource = keycloakAdminClient.realm(realm);
            var invitations = realmResource.organizations().get(orgId).invitations().list();

            return invitations.stream()
                    .map(inv -> InvitationResponse.builder()
                            .id(inv.getId())
                            .tenantId(orgId)
                            .email(inv.getEmail())
                            .firstName(inv.getFirstName())
                            .lastName(inv.getLastName())
                            .sentDate(inv.getSentDate() > 0
                                    ? Instant.ofEpochSecond(inv.getSentDate())
                                    : null)
                            .expiresAt(inv.getExpiresAt() > 0
                                    ? Instant.ofEpochSecond(inv.getExpiresAt())
                                    : null)
                            .status(mapInvitationStatus(inv.getStatus()))
                            .inviteLink(inv.getInviteLink())
                            .build())
                    .toList();
        } catch (NotFoundException e) {
            log.error("Organization not found: {}", orgId);
            throw new ApiException(ErrorCode.TENANT_NOT_FOUND, "Organization not found");
        } catch (Exception e) {
            log.error("Failed to get invitations for organization: {}", orgId, e);
            throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to retrieve invitations");
        }
    }

    public void deleteInvitation(String orgId, String invitationId) {
        try {
            RealmResource realmResource = keycloakAdminClient.realm(realm);
            try (Response response = realmResource.organizations().get(orgId).invitations().delete(invitationId)) {
                if (response.getStatus() == HttpStatus.NO_CONTENT.value()) {
                    log.info("Deleted invitation {} for organization {}", invitationId, orgId);
                } else if (response.getStatus() == 404) {
                    throw new ApiException(ErrorCode.INVITATION_NOT_FOUND, "Invitation not found");
                } else {
                    String error = response.readEntity(String.class);
                    log.error("Failed to delete invitation: orgId={}, invitationId={}, status={}, error={}",
                            orgId, invitationId, response.getStatus(), error);
                    throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to delete invitation");
                }
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to delete invitation: orgId={}, invitationId={}", orgId, invitationId, e);
            throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to delete invitation");
        }
    }

    public void resendInvitation(String orgId, String invitationId) {
        try {
            RealmResource realmResource = keycloakAdminClient.realm(realm);
            try (Response response = realmResource.organizations().get(orgId).invitations().resend(invitationId)) {
                if (response.getStatus() == HttpStatus.NO_CONTENT.value()) {
                    log.info("Resent invitation {} for organization {}", invitationId, orgId);
                } else if (response.getStatus() == 404) {
                    throw new ApiException(ErrorCode.INVITATION_NOT_FOUND, "Invitation not found");
                } else {
                    String error = response.readEntity(String.class);
                    log.error("Failed to resend invitation: orgId={}, invitationId={}, status={}, error={}",
                            orgId, invitationId, response.getStatus(), error);
                    throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to resend invitation");
                }
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to resend invitation: orgId={}, invitationId={}", orgId, invitationId, e);
            throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to resend invitation");
        }
    }

    public void deleteOrganization(String orgId) {
        try {
            keycloakAdminClient.realm(realm).organizations().get(orgId).delete();
            log.info("Deleted Keycloak organization: {}", orgId);
        } catch (Exception e) {
            log.error("Failed to delete organization: {}", orgId, e);
        }
    }

    private InvitationStatus mapInvitationStatus(OrganizationInvitationRepresentation.Status status) {
        if (status == null) {
            return InvitationStatus.PENDING;
        }

        return switch (status) {
            case PENDING -> InvitationStatus.PENDING;
            case EXPIRED -> InvitationStatus.EXPIRED;
        };
    }

}

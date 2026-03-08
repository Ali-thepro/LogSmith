package com.logsmith.core.service.keycloak;

import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Slf4j
@Service
public class KeycloakUserService {

    private final Keycloak keycloakAdminClient;
    private final String realm;

    public KeycloakUserService(Keycloak keycloakAdminClient, @Qualifier("keycloakRealm") String realm) { // TODO: use value or use qualifier
        this.keycloakAdminClient = keycloakAdminClient;
        this.realm = realm;
    }

    public String createUser(String email, String password, String firstName, String lastName) {
        try {
            RealmResource realmResource = keycloakAdminClient.realm(realm);
            UsersResource usersResource = realmResource.users();

            List<UserRepresentation> existing = usersResource.searchByEmail(email, true);
            if (!existing.isEmpty()) {
                throw new ApiException(ErrorCode.USER_EXISTS, "User already exists: " + email);
            }

            UserRepresentation user = new UserRepresentation();
            user.setEmail(email);
            user.setUsername(email);
            user.setFirstName(firstName);
            user.setLastName(lastName);
            user.setEnabled(true);
            user.setEmailVerified(false);

            CredentialRepresentation credential = new CredentialRepresentation();
            credential.setType(CredentialRepresentation.PASSWORD);
            credential.setValue(password);
            credential.setTemporary(false);
            user.setCredentials(Collections.singletonList(credential));

            try (Response response = usersResource.create(user)) {
                if (response.getStatus() == HttpStatus.CREATED.value()) {
                    String location = response.getHeaderString("Location");
                    String userId = location.substring(location.lastIndexOf("/") + 1);
                    log.info("Created Keycloak user: {}", email);
                    return userId;
                } else if (response.getStatus() == HttpStatus.CONFLICT.value()) {
                    throw new ApiException(ErrorCode.USER_EXISTS, "User already exists: " + email);
                } else {
                    throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to create user");
                }
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Keycloak user creation failed: {}", email, e);
            throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to create user");
        }
    }

    public void sendVerificationEmail(String userId) {
        try {
            RealmResource realmResource = keycloakAdminClient.realm(realm);
            realmResource.users().get(userId).sendVerifyEmail();
            log.info("Verification email sent: {}", userId);
        } catch (Exception e) {
            log.error("Failed to send verification email: {}", userId, e);
            throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to send verification email");
        }
    }

    public void deleteUser(String userId) {
        try {
            keycloakAdminClient.realm(realm).users().delete(userId);
            log.info("Deleted Keycloak user: {}", userId);
        } catch (Exception e) {
            log.error("Failed to delete user: {}", userId, e);
        }
    }

    public void updateUser(String userId, String firstName, String lastName) {
        try {
            RealmResource realmResource = keycloakAdminClient.realm(realm);
            UserResource userResource = realmResource.users().get(userId);
            UserRepresentation user = userResource.toRepresentation();

            if (firstName != null) user.setFirstName(firstName);
            if (lastName != null) user.setLastName(lastName);

            userResource.update(user);
            log.info("Updated Keycloak user: {}", userId);
        } catch (Exception e) {
            log.error("Failed to update user: {}", userId, e);
            throw new ApiException(ErrorCode.KEYCLOAK_ERROR, "Failed to update user");
        }
    }
}

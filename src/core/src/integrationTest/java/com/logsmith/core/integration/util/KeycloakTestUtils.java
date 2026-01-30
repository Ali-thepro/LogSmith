package com.logsmith.core.integration.util;

import jakarta.ws.rs.core.Response;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.OrganizationRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

public final class KeycloakTestUtils {

    private static final String TEST_CLIENT_ID = "test-client";
    private static final String TEST_CLIENT_SECRET = "zOslr8eN7KIElb2Fn0qwwdvVm1QIK9n3";
    private static final String REALM = "logsmith";
    private static final RestTemplate restTemplate = new RestTemplate();

    private KeycloakTestUtils() {}

    public static String getAccessToken(String keycloakUrl, String username, String password) {
        String tokenUrl = keycloakUrl + "/realms/" + REALM + "/protocol/openid-connect/token";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type", "password");
        body.add("client_id", TEST_CLIENT_ID);
        body.add("client_secret", TEST_CLIENT_SECRET);
        body.add("username", username);
        body.add("password", password);
        body.add("scope", "openid profile roles email organization:*");

        HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

        ResponseEntity<Map> response = restTemplate.postForEntity(tokenUrl, request, Map.class);

        if (response.getBody() != null && response.getBody().containsKey("access_token")) {
            return (String) response.getBody().get("access_token");
        }

        throw new RuntimeException("Failed to get access token");
    }

    public static Keycloak createAdminClient(String keycloakUrl) {
        return KeycloakBuilder.builder()
                .serverUrl(keycloakUrl)
                .realm("master")
                .clientId("admin-cli")
                .username("admin")
                .password("admin")
                .build();
    }

    public static String createUser(Keycloak adminClient, String email, String password,
                                    String firstName, String lastName) {
        UserRepresentation user = new UserRepresentation();
        user.setUsername(email);
        user.setEmail(email);
        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEnabled(true);
        user.setEmailVerified(true);

        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(password);
        credential.setTemporary(false);

        user.setCredentials(List.of(credential));

        Response response = adminClient.realm(REALM).users().create(user);

        if (response.getStatus() != 201) {
            throw new RuntimeException("Failed to create Keycloak user: " + response.getStatus());
        }

        String location = response.getHeaderString("Location");
        response.close();

        return location.substring(location.lastIndexOf("/") + 1);
    }

    public static void deleteUser(Keycloak adminClient, String keycloakUserId) {
        try {
            adminClient.realm(REALM).users().delete(keycloakUserId);
        } catch (Exception e) {
            // Ignore
        }
    }

    public static void deleteOrganization(Keycloak adminClient, String organizationId) {
        try {
            adminClient.realm(REALM).organizations().get(organizationId).delete();
        } catch (Exception e) {
            // Ignore
        }
    }

    public static void addUserToOrganization(Keycloak adminClient, String organizationId, String userId) {
        adminClient.realm(REALM)
                .organizations()
                .get(organizationId)
                .members()
                .addMember(userId);
    }

    public static String createKeycloakOrganization(Keycloak adminClient, String name) {
        OrganizationRepresentation org = new OrganizationRepresentation();
        org.setName(name);
        org.setEnabled(true);

        Response response = adminClient.realm("logsmith").organizations().create(org);
        if (response.getStatus() != 201) {
            throw new RuntimeException("Failed to create Keycloak organization: " + response.getStatus());
        }

        String location = response.getHeaderString("Location");
        response.close();
        return location.substring(location.lastIndexOf("/") + 1);
    }
}

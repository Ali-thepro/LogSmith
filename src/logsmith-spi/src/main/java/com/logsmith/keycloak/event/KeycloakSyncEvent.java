package com.logsmith.keycloak.event;


public record KeycloakSyncEvent(
        String eventType,       // MEMBERSHIP_CHANGE, USER_REGISTERED, USER_UPDATED
        String operation,       // CREATE, DELETE, UPDATE

        String keycloakUserId,
        String email,
        String firstName,
        String lastName,

        // null for user updated
        String keycloakOrgId,
        String orgAlias,
        String orgName,

        long timestamp
) {

    public static KeycloakSyncEvent membershipChange(
            String userId, String email, String firstName, String lastName,
            String orgId, String orgAlias, String orgName, String operation) {
        return new KeycloakSyncEvent(
                "MEMBERSHIP_CHANGE", operation,
                userId, email, firstName, lastName,
                orgId, orgAlias, orgName,
                System.currentTimeMillis()
        );
    }

    public static KeycloakSyncEvent userRegistered(
            String userId, String email, String firstName, String lastName,
            String orgId, String orgAlias, String orgName) {
        return new KeycloakSyncEvent(
                "USER_REGISTERED", "CREATE",
                userId, email, firstName, lastName,
                orgId, orgAlias, orgName,
                System.currentTimeMillis()
        );
    }

    public static KeycloakSyncEvent userUpdated(
            String userId, String email, String firstName, String lastName) {
        return new KeycloakSyncEvent(
                "USER_UPDATED", "UPDATE",
                userId, email, firstName, lastName,
                null, null, null,
                System.currentTimeMillis()
        );
    }

}

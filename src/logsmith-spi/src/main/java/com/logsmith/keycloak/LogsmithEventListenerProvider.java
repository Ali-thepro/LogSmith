package com.logsmith.keycloak;

import com.logsmith.keycloak.event.EventPublisher;
import com.logsmith.keycloak.event.KeycloakSyncEvent;
import org.jboss.logging.Logger;
import org.keycloak.events.Event;
import org.keycloak.events.EventListenerProvider;
import org.keycloak.events.admin.AdminEvent;
import org.keycloak.events.admin.OperationType;
import org.keycloak.events.admin.ResourceType;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.RealmModel;
import org.keycloak.models.UserModel;
import org.keycloak.organization.OrganizationProvider;


public class LogsmithEventListenerProvider implements EventListenerProvider {

    private static final Logger log = Logger.getLogger(LogsmithEventListenerProvider.class);

    private final KeycloakSession session;
    private final EventPublisher publisher;

    public LogsmithEventListenerProvider(KeycloakSession session, EventPublisher publisher) {
        this.session = session;
        this.publisher = publisher;
    }

    @Override
    public void onEvent(Event event) {
        String eventType = event.getType().name();
        log.infof("UserEvent: type=%s, userId=%s", eventType, event.getUserId());

        switch (eventType) {
            case "REGISTER" -> handleUserRegistered(event);
            case "INVITE_ORG" -> handleInviteAccepted(event);
            case "UPDATE_PROFILE", "VERIFY_PROFILE" -> handleProfileUpdated(event);
            default -> {
                // Ignore other user events
            }
        }
    }

    private void handleUserRegistered(Event event) {
        log.infof("User registered: userId=%s", event.getUserId());
        String userId = event.getUserId();
        RealmModel realm = session.realms().getRealm(event.getRealmId());
        UserModel user = session.users().getUserById(realm, userId);

        if (user == null) {
            log.warnf("User not found: %s", userId);
            return;
        }

        // Check if user is part of any organization
        OrganizationProvider orgProvider = session.getProvider(OrganizationProvider.class);
        var orgs = orgProvider.getByMember(user).toList();

        if (orgs.isEmpty()) {
            // User registered without org
            KeycloakSyncEvent syncEvent = KeycloakSyncEvent.userRegistered(
                    userId, user.getEmail(), user.getFirstName(), user.getLastName(),
                    null, null, null
            );
            publisher.publish(syncEvent);
            log.infof("Published user registration event: %s", user.getEmail());
        } else {
            // User registered with org membership
            for (var org : orgs) {
                KeycloakSyncEvent syncEvent = KeycloakSyncEvent.userRegistered(
                        userId, user.getEmail(), user.getFirstName(), user.getLastName(),
                        org.getId(), org.getAlias(), org.getName()
                );
                publisher.publish(syncEvent);
                log.infof("Published user registration event %s for org %s", user.getEmail(), org.getAlias());
            }
        }
    }

    private void handleInviteAccepted(Event event) {
        log.infof("User accepted org invite: userId=%s", event.getUserId());
        String userId = event.getUserId();
        RealmModel realm = session.realms().getRealm(event.getRealmId());
        UserModel user = session.users().getUserById(realm, userId);

        if (user == null) {
            log.warnf("User not found: %s", userId);
            return;
        }

        OrganizationProvider orgProvider = session.getProvider(OrganizationProvider.class);
        orgProvider.getByMember(user).forEach(org -> {
            KeycloakSyncEvent syncEvent = KeycloakSyncEvent.membershipChange(
                    userId, user.getEmail(), user.getFirstName(), user.getLastName(),
                    org.getId(), org.getAlias(), org.getName(), "CREATE"
            );
            publisher.publish(syncEvent);
            log.infof("Published membership event for invite: user=%s, org=%s", user.getEmail(), org.getAlias());
        });
    }

    private void handleProfileUpdated(Event event) {
        log.infof("User profile updated: userId=%s", event.getUserId());
        String userId = event.getUserId();
        RealmModel realm = session.realms().getRealm(event.getRealmId());
        UserModel user = session.users().getUserById(realm, userId);

        if (user == null) {
            log.warnf("User not found: %s", userId);
            return;
        }

        KeycloakSyncEvent syncEvent = KeycloakSyncEvent.userUpdated(
                userId, user.getEmail(), user.getFirstName(), user.getLastName()
        );
        publisher.publish(syncEvent);
        log.infof("Published user update event: %s", user.getEmail());
    }

    @Override
    public void onEvent(AdminEvent event, boolean includeRepresentation) {
        ResourceType resourceType = event.getResourceType();
        OperationType operation = event.getOperationType();

        log.infof("AdminEvent: resourceType=%s, operation=%s, path=%s",
                resourceType, operation, event.getResourcePath());
    }

    @Override
    public void close() {
        // Do nothing
    }
}

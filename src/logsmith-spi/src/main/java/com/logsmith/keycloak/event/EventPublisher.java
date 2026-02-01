package com.logsmith.keycloak.event;

/**
 * Interface for publishing events from Keycloak.
 * Allows swapping HTTP for Kafka in the future.
 */
public interface EventPublisher {

    /**
     * Publish a sync event.
     *
     * @param event the event to publish
     */
    void publish(KeycloakSyncEvent event);

    /**
     * Close resources used by the publisher.
     */
    void close();
}

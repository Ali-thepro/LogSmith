package com.logsmith.keycloak;

import com.logsmith.keycloak.event.EventPublisher;
import com.logsmith.keycloak.publisher.HttpEventPublisher;
import org.jboss.logging.Logger;
import org.keycloak.Config;
import org.keycloak.events.EventListenerProvider;
import org.keycloak.events.EventListenerProviderFactory;
import org.keycloak.models.KeycloakSession;
import org.keycloak.models.KeycloakSessionFactory;


public class LogsmithEventListenerProviderFactory implements EventListenerProviderFactory {

    private static final Logger log = Logger.getLogger(LogsmithEventListenerProviderFactory.class);

    public static final String PROVIDER_ID = "logsmith-user-sync";
    private static final String DEFAULT_WEBHOOK_URL = "http://host.docker.internal:8080/api/internal/webhook/user-org-sync";
    private static final String DEFAULT_WEBHOOK_SECRET = "dev-webhook-secret";

    private EventPublisher publisher;

    @Override
    public EventListenerProvider create(KeycloakSession session) {
        return new LogsmithEventListenerProvider(session, publisher);
    }

    @Override
    public void init(Config.Scope config) {
        String webhookUrl = config.get("webhookUrl", DEFAULT_WEBHOOK_URL);
        String webhookSecret = config.get("webhookSecret", DEFAULT_WEBHOOK_SECRET);

        log.infof("Initialising LogSmith Event Listener SPI with webhook URL: %s", webhookUrl);

        this.publisher = new HttpEventPublisher(webhookUrl, webhookSecret);
    }

    @Override
    public void postInit(KeycloakSessionFactory factory) {
        // No post-initialization needed
    }

    @Override
    public void close() {
        if (publisher != null) {
            publisher.close();
        }
    }

    @Override
    public String getId() {
        return PROVIDER_ID;
    }
}

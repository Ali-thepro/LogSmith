package com.logsmith.keycloak.publisher;

import com.google.gson.Gson;
import com.logsmith.keycloak.event.EventPublisher;
import com.logsmith.keycloak.event.KeycloakSyncEvent;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.jboss.logging.Logger;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * HTTP-based event publisher that sends events to a webhook endpoint.
 */
public class HttpEventPublisher implements EventPublisher {

    private static final Logger log = Logger.getLogger(HttpEventPublisher.class);
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final Gson gson = new Gson();

    private final String webhookUrl;
    private final String webhookSecret;
    private final OkHttpClient client;

    /**
     * @see <a href="https://www.baeldung.com/guide-to-okhttp">https://www.baeldung.com/guide-to-okhttp</a>
     */
    public HttpEventPublisher(String webhookUrl, String webhookSecret) {
        this.webhookUrl = webhookUrl;
        this.webhookSecret = webhookSecret;
        this.client = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build();
    }

    @Override
    public void publish(KeycloakSyncEvent event) {
        try {
            String jsonBody = gson.toJson(event);
            String signature = computeSignature(jsonBody);

            RequestBody body = RequestBody.create(jsonBody, JSON);
            Request request = new Request.Builder()
                    .url(webhookUrl)
                    .header("Content-Type", "application/json")
                    .header("X-Webhook-Signature", signature)
                    .header("X-Webhook-Timestamp", String.valueOf(event.timestamp()))
                    .post(body)
                    .build();

            log.infof("Publishing event to %s: type=%s, operation=%s, userId=%s, orgId=%s",
                    webhookUrl, event.eventType(), event.operation(),
                    event.keycloakUserId(), event.keycloakOrgId());

            try (Response response = client.newCall(request).execute()) {
                if (response.isSuccessful()) {
                    log.infof("Event published successfully: %d", response.code());
                } else {
                    log.errorf("Failed to publish event: %d - %s", response.code(), response.message());
                }
            }
        } catch (Exception e) {
            log.errorf(e, "Error publishing event: %s", e.getMessage());
        }
    }

    private String computeSignature(String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            SecretKeySpec secretKey = new SecretKeySpec(
                    webhookSecret.getBytes(StandardCharsets.UTF_8),
                    HMAC_SHA256
            );
            mac.init(secretKey);
            byte[] hmacBytes = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hmacBytes);
        } catch (Exception e) {
            throw new RuntimeException("Failed to compute HMAC signature", e);
        }
    }

    @Override
    public void close() {
        client.dispatcher().executorService().shutdown();
        client.connectionPool().evictAll();
    }
}

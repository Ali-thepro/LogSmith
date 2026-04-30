package com.logsmith.ingest;

import com.logsmith.ingest.metrics.IngestMetrics;
import com.logsmith.parser.model.LogWrapper;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/ingest")
public class LogIngestController {

    private static final String X_SERVICE_ID_HEADER = "X-SERVICE-ID";
    private static final String X_PARSER_PROFILE_ID_HEADER = "X-PARSER-PROFILE-ID";
    private static final String X_TENANT_ID_HEADER = "X-TENANT-ID";

    private final KafkaTemplate<String, LogWrapper> kafkaTemplate;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;
    private final IngestMetrics ingestMetrics;

    public LogIngestController(KafkaTemplate<String, LogWrapper> kafkaTemplate,
                               CircuitBreakerRegistry circuitBreakerRegistry,
                               RetryRegistry retryRegistry,
                               IngestMetrics ingestMetrics) {
        this.kafkaTemplate = kafkaTemplate;
        this.circuitBreaker = circuitBreakerRegistry.circuitBreaker("kafka-producer");
        this.retry = retryRegistry.retry("kafka-producer");
        this.ingestMetrics = ingestMetrics;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> ingestJsonLogs(
            @RequestHeader(X_TENANT_ID_HEADER) String tenantIdStr,
            @RequestHeader(X_SERVICE_ID_HEADER) String serviceIdStr,
            @RequestHeader(value = X_PARSER_PROFILE_ID_HEADER, required = false) String parserProfileIdStr,
            @RequestBody List<Map<String, Object>> logEntries) {

        if (logEntries == null || logEntries.isEmpty()) {
            return ResponseEntity.badRequest().body("Log entries cannot be null or empty");
        }

        for (int i = 0; i < logEntries.size(); i++) {
            Map<String, Object> entry = logEntries.get(i);
            if (entry == null || !entry.containsKey("log")) {
                return ResponseEntity.badRequest().body("Entry " + i + " missing required 'log' field");
            }
            Object logObj = entry.get("log");
            if (!(logObj instanceof String logData) || logData.isBlank()) {
                return ResponseEntity.badRequest().body("Entry " + i + " has invalid or empty 'log' field");
            }
        }

        final UUID tenantId;
        final UUID serviceId;
        final UUID parserProfileId;
        try {
            tenantId = UUID.fromString(tenantIdStr);
            serviceId = UUID.fromString(serviceIdStr);
            parserProfileId = (parserProfileIdStr != null && !parserProfileIdStr.isBlank())
                    ? UUID.fromString(parserProfileIdStr)
                    : null;
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Invalid UUID in X-TENANT-ID, X-SERVICE-ID or X-PARSER-PROFILE-ID");
        }

        final UUID profileId = parserProfileId;
        List<LogWrapper> wrappers = logEntries.stream()
                .map(entry -> new LogWrapper(tenantId, serviceId, profileId, entry.get("log")))
                .toList();

        long totalBytes = 0L;
        for (LogWrapper wrapper : wrappers) {
            Object payload = wrapper.getPayload();
            if (payload instanceof String str) {
                totalBytes += str.getBytes(StandardCharsets.UTF_8).length;
            }
        }
        ingestMetrics.recordIngested(totalBytes, wrappers.size());

        return sendWithResilience(wrappers);
    }

    private ResponseEntity<String> sendWithResilience(List<LogWrapper> wrappers) {
        if (!circuitBreaker.tryAcquirePermission()) {
            System.err.println("Circuit is OPEN - rejecting request");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("Service temporarily unavailable");
        }

        long start = System.nanoTime();
        try {
            for (LogWrapper wrapper : wrappers) {
                String topic = "logs.raw." + wrapper.getTenantId() + "." + wrapper.getServiceId();;
                System.out.println("Sending to Kafka topic '" + topic + "': " + wrapper.getPayload());
                Retry.decorateCheckedRunnable(retry, () ->
                    kafkaTemplate.send(topic, wrapper).get(5, TimeUnit.SECONDS)
                ).run();
            }

            circuitBreaker.onSuccess(System.nanoTime() - start, TimeUnit.NANOSECONDS);
            return ResponseEntity.accepted().build();

        } catch (Throwable e) {
            circuitBreaker.onError(System.nanoTime() - start, TimeUnit.NANOSECONDS, e);
            System.err.println("Kafka failed after retries: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("Failed to process logs");
        }
    }
}

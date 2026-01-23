package com.logsmith.ingest;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/ingest")
public class LogIngestController {

    private final KafkaTemplate<String, LogWrapper> kafkaTemplate;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;

    public LogIngestController(KafkaTemplate<String, LogWrapper> kafkaTemplate,
                               CircuitBreakerRegistry circuitBreakerRegistry,
                               RetryRegistry retryRegistry) {
        this.kafkaTemplate = kafkaTemplate;
        this.circuitBreaker = circuitBreakerRegistry.circuitBreaker("kafka-producer");
        this.retry = retryRegistry.retry("kafka-producer");
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> ingestJsonLogs(@RequestBody List<Map<String, Object>> logEntries) {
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

        List<LogWrapper> wrappers = logEntries.stream()
                .map(entry -> new LogWrapper("admin", entry.get("log")))
                .toList();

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
                System.out.println("Sending to Kafka: " + wrapper.getPayload());
                Retry.decorateCheckedRunnable(retry, () ->
                    kafkaTemplate.send("logs.raw", wrapper).get(5, TimeUnit.SECONDS)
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

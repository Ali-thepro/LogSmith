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
        // Retry is INSIDE circuit breaker: all retries count as 1 CB failure if they all fail
        this.retry = retryRegistry.retry("kafka-producer");
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> ingestJsonLogs(@RequestBody List<Map<String, Object>> logEntries) {

        // Validation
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

        // Check if circuit breaker allows the call
        if (!circuitBreaker.tryAcquirePermission()) {
            System.err.println("Circuit is OPEN - rejecting request");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("Service temporarily unavailable");
        }

        long start = System.nanoTime();
        try {
            for (Map<String, Object> entry : logEntries) {
                String logData = (String) entry.get("log");
                LogWrapper wrapper = new LogWrapper("admin", logData);
                System.out.println("Sending to Kafka: " + logData);

                // Retry wraps the Kafka send - all retries count as 1 CB failure if they all fail
                Retry.decorateCheckedRunnable(retry, () ->
                    kafkaTemplate.send("logs.raw", wrapper).get(5, TimeUnit.SECONDS)
                ).run();
            }

            // Record success (only counted once after all retries succeed)
            long duration = System.nanoTime() - start;
            circuitBreaker.onSuccess(duration, TimeUnit.NANOSECONDS);
            return ResponseEntity.accepted().build();

        } catch (Throwable e) {
            // Record failure (only counted once even if retried multiple times)
            long duration = System.nanoTime() - start;
            circuitBreaker.onError(duration, TimeUnit.NANOSECONDS, e);
            System.err.println("Kafka failed after retries: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("Failed to process logs");
        }
    }

    @PostMapping(consumes = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> ingestTextLog(@RequestBody String logEntry) {

        // Validation
        if (logEntry == null || logEntry.isBlank()) {
            return ResponseEntity.badRequest().body("Log entry cannot be null or empty");
        }


        if (!circuitBreaker.tryAcquirePermission()) {
            System.err.println("Circuit is OPEN - rejecting request");
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("Service temporarily unavailable");
        }

        long start = System.nanoTime();
        try {
            LogWrapper wrapper = new LogWrapper("admin", logEntry);
            System.out.println("Sending to Kafka: " + logEntry);

            // Retry wraps the Kafka send - all retries count as 1 CB failure if they all fail
            Retry.decorateCheckedRunnable(retry, () ->
                kafkaTemplate.send("logs.raw", wrapper).get(5, TimeUnit.SECONDS)
            ).run();

            long duration = System.nanoTime() - start;
            circuitBreaker.onSuccess(duration, TimeUnit.NANOSECONDS);
            return ResponseEntity.accepted().build();

        } catch (Throwable e) {
            long duration = System.nanoTime() - start;
            circuitBreaker.onError(duration, TimeUnit.NANOSECONDS, e);
            System.err.println("Kafka failed after retries: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("Failed to process log");
        }
    }
}

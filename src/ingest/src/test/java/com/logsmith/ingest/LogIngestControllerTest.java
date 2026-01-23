package com.logsmith.ingest;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LogIngestControllerTest {

    @Mock
    private KafkaTemplate<String, LogWrapper> kafkaTemplate;

    @Mock
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @Mock
    private CircuitBreaker circuitBreaker;

    @Mock
    private RetryRegistry retryRegistry;

    private Retry retry;

    private LogIngestController controller;

    @BeforeEach
    void setUp() {
        when(circuitBreakerRegistry.circuitBreaker("kafka-producer")).thenReturn(circuitBreaker);

        // Use real Retry with 1 attempt (no actual retries) for unit tests
        RetryConfig config = RetryConfig.custom().maxAttempts(1).build();
        retry = Retry.of("kafka-producer", config);
        when(retryRegistry.retry("kafka-producer")).thenReturn(retry);

        controller = new LogIngestController(kafkaTemplate, circuitBreakerRegistry, retryRegistry);
    }

    @Test
    void ingestJsonLogs_sendsWrappedLogToKafka() {
        when(circuitBreaker.tryAcquirePermission()).thenReturn(true);
        when(kafkaTemplate.send(any(), any())).thenReturn(CompletableFuture.completedFuture(null));

        String jsonLogMessage =
                "{\"timestamp\":\"2023-10-27T10:00:00Z\",\"level\":\"INFO\",\"message\":\"User logged in\"}";

        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("log", jsonLogMessage);
        List<Map<String, Object>> logs = Collections.singletonList(logEntry);
        controller.ingestJsonLogs(logs);

        verify(kafkaTemplate, times(1)).send(eq("logs.raw"), any(LogWrapper.class));
    }

    @Test
    void ingestTextLog_sendsWrappedTextLogToKafka() {
        when(circuitBreaker.tryAcquirePermission()).thenReturn(true);
        when(kafkaTemplate.send(any(), any())).thenReturn(CompletableFuture.completedFuture(null));

        String logMessage = "plain-text-log";
        controller.ingestTextLog(logMessage);

        verify(kafkaTemplate, times(1)).send(eq("logs.raw"), any(LogWrapper.class));
    }

    @Test
    void ingestTextLog_circuitOpen_returns503() {
        when(circuitBreaker.tryAcquirePermission()).thenReturn(false);

        var response = controller.ingestTextLog("test");

        assertEquals(503, response.getStatusCode().value());
        verify(kafkaTemplate, never()).send(any(), any());
    }

    // Validation tests

    @Test
    void ingestJsonLogs_emptyList_returns400() {
        var response = controller.ingestJsonLogs(Collections.emptyList());

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().contains("cannot be null or empty"));
        verify(kafkaTemplate, never()).send(any(), any());
    }

    @Test
    void ingestJsonLogs_missingLogField_returns400() {
        Map<String, Object> entry = new HashMap<>();
        entry.put("other", "value");

        var response = controller.ingestJsonLogs(Collections.singletonList(entry));

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().contains("missing required 'log' field"));
        verify(kafkaTemplate, never()).send(any(), any());
    }

    @Test
    void ingestJsonLogs_emptyLogField_returns400() {
        Map<String, Object> entry = new HashMap<>();
        entry.put("log", "   ");

        var response = controller.ingestJsonLogs(Collections.singletonList(entry));

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().contains("invalid or empty"));
        verify(kafkaTemplate, never()).send(any(), any());
    }

    @Test
    void ingestTextLog_emptyLog_returns400() {
        var response = controller.ingestTextLog("   ");

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().contains("cannot be null or empty"));
        verify(kafkaTemplate, never()).send(any(), any());
    }
}

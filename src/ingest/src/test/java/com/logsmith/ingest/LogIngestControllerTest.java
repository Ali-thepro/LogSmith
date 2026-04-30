package com.logsmith.ingest;

import com.logsmith.ingest.metrics.IngestMetrics;
import com.logsmith.parser.model.LogWrapper;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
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
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LogIngestControllerTest {

    private static final UUID TENANT_ID = UUID.randomUUID();
    private static final UUID SERVICE_ID = UUID.randomUUID();
    private static final UUID PARSER_PROFILE_ID = UUID.randomUUID();
    private static final String TENANT_ID_STR = TENANT_ID.toString();
    private static final String SERVICE_ID_STR = SERVICE_ID.toString();
    private static final String PARSER_PROFILE_ID_STR = PARSER_PROFILE_ID.toString();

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

        RetryConfig config = RetryConfig.custom().maxAttempts(1).build();
        retry = Retry.of("kafka-producer", config);
        when(retryRegistry.retry("kafka-producer")).thenReturn(retry);

        IngestMetrics ingestMetrics = new IngestMetrics(new SimpleMeterRegistry());
        controller = new LogIngestController(kafkaTemplate, circuitBreakerRegistry, retryRegistry, ingestMetrics);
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
        controller.ingestJsonLogs(TENANT_ID_STR, SERVICE_ID_STR, PARSER_PROFILE_ID_STR, logs);

        verify(kafkaTemplate, times(1)).send(eq("logs.raw." + TENANT_ID.toString() + "." + SERVICE_ID.toString()), any(LogWrapper.class));
    }

    @Test
    void ingestJsonLogs_invalidServiceId_returns400() {
        var response = controller.ingestJsonLogs(TENANT_ID_STR, "invalid-uuid", PARSER_PROFILE_ID_STR, Collections.singletonList(Map.of("log", "msg")));

        assertEquals(400, response.getStatusCode().value());
        verify(kafkaTemplate, never()).send(any(), any());
    }

    @Test
    void ingestJsonLogs_emptyList_returns400() {
        var response = controller.ingestJsonLogs(TENANT_ID_STR, SERVICE_ID_STR, PARSER_PROFILE_ID_STR, Collections.emptyList());

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().contains("cannot be null or empty"));
        verify(kafkaTemplate, never()).send(any(), any());
    }

    @Test
    void ingestJsonLogs_missingLogField_returns400() {
        Map<String, Object> entry = new HashMap<>();
        entry.put("other", "value");

        var response = controller.ingestJsonLogs(TENANT_ID_STR, SERVICE_ID_STR, PARSER_PROFILE_ID_STR, Collections.singletonList(entry));

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().contains("missing required 'log' field"));
        verify(kafkaTemplate, never()).send(any(), any());
    }

    @Test
    void ingestJsonLogs_emptyLogField_returns400() {
        Map<String, Object> entry = new HashMap<>();
        entry.put("log", "   ");

        var response = controller.ingestJsonLogs(TENANT_ID_STR, SERVICE_ID_STR, PARSER_PROFILE_ID_STR, Collections.singletonList(entry));

        assertEquals(400, response.getStatusCode().value());
        assertTrue(response.getBody().contains("invalid or empty"));
        verify(kafkaTemplate, never()).send(any(), any());
    }
}

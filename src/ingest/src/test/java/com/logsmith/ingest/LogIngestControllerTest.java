package com.logsmith.ingest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LogIngestControllerTest {

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @InjectMocks
    private LogIngestController controller;

    @Test
    void testIngestJsonLogs() {

        String jsonLogMessage = "{\"timestamp\": \"2023-10-27T10:00:00Z\", \"level\": \"INFO\", \"message\": \"User logged in\"}";

        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("log", jsonLogMessage);
        List<Map<String, Object>> logs = Collections.singletonList(logEntry);

        controller.ingestJsonLogs(logs);

        verify(kafkaTemplate, times(1)).send("logs.raw", jsonLogMessage);
    }

    @Test
    void testIngestTextLog() {

        String logMessage = "plain-text-log";

        controller.ingestTextLog(logMessage);

        verify(kafkaTemplate, times(1)).send("logs.raw", logMessage);
    }
}
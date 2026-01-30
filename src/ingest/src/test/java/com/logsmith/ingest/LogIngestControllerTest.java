package com.logsmith.ingest;

import com.fasterxml.jackson.core.JsonProcessingException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LogIngestControllerTest {

    @Mock
    private KafkaTemplate<String, LogWrapper> kafkaTemplate;

    @InjectMocks
    private LogIngestController controller;

    @Test
    void ingestJsonLogs_sendsWrappedLogToKafka() throws JsonProcessingException {

        String jsonLogMessage =
                "{\"timestamp\":\"2023-10-27T10:00:00Z\",\"level\":\"INFO\",\"message\":\"User logged in\"}";

        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("log", jsonLogMessage);

        List<Map<String, Object>> logs = Collections.singletonList(logEntry);

        controller.ingestJsonLogs(logs);

        ArgumentCaptor<LogWrapper> captor = ArgumentCaptor.forClass(LogWrapper.class);

        verify(kafkaTemplate, times(1))
                .send(eq("logs.raw"), captor.capture());

        LogWrapper sent = captor.getValue();

        assertEquals("admin", sent.getTenantId());
        assertEquals(jsonLogMessage, sent.getPayload());
    }

    @Test
    void ingestTextLog_sendsWrappedTextLogToKafka() throws JsonProcessingException {

        String logMessage = "plain-text-log";

        controller.ingestTextLog(logMessage);

        ArgumentCaptor<LogWrapper> captor = ArgumentCaptor.forClass(LogWrapper.class);

        verify(kafkaTemplate, times(1))
                .send(eq("logs.raw"), captor.capture());

        LogWrapper sent = captor.getValue();

        assertEquals("admin", sent.getTenantId());
        assertEquals(logMessage, sent.getPayload());
    }
}
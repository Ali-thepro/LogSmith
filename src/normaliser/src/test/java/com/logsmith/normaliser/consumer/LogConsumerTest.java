package com.logsmith.normaliser.consumer;

import com.logsmith.parser.dto.ParserProfileDto;
import com.logsmith.normaliser.metrics.NormaliserMetrics;
import com.logsmith.normaliser.service.CachedProfileService;
import com.logsmith.normaliser.service.NormalisationService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import com.logsmith.parser.model.LogFormat;
import com.logsmith.parser.model.LogWrapper;
import com.logsmith.parser.model.TimestampSource;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LogConsumerTest {

    @Mock
    private CachedProfileService cachedProfileService;

    @Mock
    private NormalisationService normalisationService;

    @Mock
    private KafkaTemplate<String, Map<String, Object>> kafkaTemplate;

    @Mock
    private Acknowledgment ack;

    @Captor
    private ArgumentCaptor<String> topicCaptor;

    @Captor
    private ArgumentCaptor<Map<String, Object>> messageCaptor;

    private LogConsumer consumer;

    @BeforeEach
    void setUp() {
        NormaliserMetrics metrics = new NormaliserMetrics(new SimpleMeterRegistry());
        consumer = new LogConsumer(cachedProfileService, normalisationService, kafkaTemplate, metrics);
        ReflectionTestUtils.setField(consumer, "dlqTopic", "logs.dlq.normaliser");
    }

    @Test
    void shouldNormaliseAndProduceToOutputTopic() throws Exception {
        UUID tenantId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();
        UUID profileId = UUID.randomUUID();
        LogWrapper wrapper = new LogWrapper(tenantId, serviceId, profileId, "ERROR test");

        ConsumerRecord<String, LogWrapper> record = new ConsumerRecord<>(
                "logs.raw." + tenantId + "." + serviceId, 0, 0, null, wrapper);

        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.GROK)
                .timestampSource(TimestampSource.INGEST_TIME)
                .version(1)
                .build();

        Map<String, Object> normalised = Map.of("level", "ERROR", "message", "test");

        when(cachedProfileService.getProfile(profileId)).thenReturn(Optional.of(profile));
        when(normalisationService.normalise(wrapper, profile)).thenReturn(normalised);
        when(kafkaTemplate.send(anyString(), any())).thenReturn(CompletableFuture.completedFuture(null));

        consumer.consume(record, ack);

        verify(kafkaTemplate).send(
                eq("logs.normalised." + tenantId + "." + serviceId), eq(normalised));
        verify(ack).acknowledge();
    }

    @Test
    void shouldSendToDlqWhenProfileNotFound() throws Exception {
        UUID tenantId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();
        UUID profileId = UUID.randomUUID();
        LogWrapper wrapper = new LogWrapper(tenantId, serviceId, profileId, "test");

        ConsumerRecord<String, LogWrapper> record = new ConsumerRecord<>(
                "logs.raw.test", 0, 0, null, wrapper);

        when(cachedProfileService.getProfile(profileId)).thenReturn(Optional.empty());
        when(kafkaTemplate.send(anyString(), any())).thenReturn(CompletableFuture.completedFuture(null));

        consumer.consume(record, ack);

        verify(kafkaTemplate).send(eq("logs.dlq.normaliser"), messageCaptor.capture());
        assertThat(messageCaptor.getValue()).containsEntry("error", "Parser profile not found: " + profileId);
        verify(ack).acknowledge();
        verify(normalisationService, never()).normalise(any(), any());
    }

    @Test
    void shouldSendToDlqWhenParserProfileIdNull() throws Exception {
        LogWrapper wrapper = new LogWrapper();
        wrapper.setTenantId(UUID.randomUUID());
        wrapper.setServiceId(UUID.randomUUID());
        wrapper.setPayload("test");

        ConsumerRecord<String, LogWrapper> record = new ConsumerRecord<>(
                "logs.raw.test", 0, 0, null, wrapper);

        when(kafkaTemplate.send(anyString(), any())).thenReturn(CompletableFuture.completedFuture(null));

        consumer.consume(record, ack);

        verify(kafkaTemplate).send(eq("logs.dlq.normaliser"), any());
        verify(ack).acknowledge();
    }

    @Test
    void shouldSendToDlqOnProcessingException() throws Exception {
        UUID profileId = UUID.randomUUID();
        LogWrapper wrapper = new LogWrapper(UUID.randomUUID(), UUID.randomUUID(), profileId, "test");

        ConsumerRecord<String, LogWrapper> record = new ConsumerRecord<>(
                "logs.raw.test", 0, 0, null, wrapper);

        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.GROK)
                .version(1)
                .build();

        when(cachedProfileService.getProfile(profileId)).thenReturn(Optional.of(profile));
        when(normalisationService.normalise(any(), any())).thenThrow(new RuntimeException("Parse error"));
        when(kafkaTemplate.send(anyString(), any())).thenReturn(CompletableFuture.completedFuture(null));

        consumer.consume(record, ack);

        verify(kafkaTemplate).send(eq("logs.dlq.normaliser"), messageCaptor.capture());
        assertThat(messageCaptor.getValue().get("error")).isEqualTo("Parse error");
        verify(ack).acknowledge();
    }

    @Test
    void shouldAcknowledgeAfterProcessing() throws Exception {
        UUID profileId = UUID.randomUUID();
        LogWrapper wrapper = new LogWrapper(UUID.randomUUID(), UUID.randomUUID(), profileId, "ERROR test");

        ConsumerRecord<String, LogWrapper> record = new ConsumerRecord<>(
                "logs.raw.test", 0, 0, null, wrapper);

        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.GROK)
                .parsingRules("{\"pattern\": \"%{WORD:level} %{GREEDYDATA:message}\"}")
                .timestampSource(TimestampSource.INGEST_TIME)
                .version(1)
                .build();

        when(cachedProfileService.getProfile(profileId)).thenReturn(Optional.of(profile));
        when(normalisationService.normalise(any(), any())).thenReturn(Map.of());
        when(kafkaTemplate.send(anyString(), any())).thenReturn(CompletableFuture.completedFuture(null));

        consumer.consume(record, ack);

        verify(ack, times(1)).acknowledge();
    }
}

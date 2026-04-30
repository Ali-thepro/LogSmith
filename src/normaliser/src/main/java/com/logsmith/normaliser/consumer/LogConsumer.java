package com.logsmith.normaliser.consumer;

import com.logsmith.parser.dto.ParserProfileDto;
import com.logsmith.normaliser.metrics.NormaliserMetrics;
import com.logsmith.normaliser.service.CachedProfileService;
import com.logsmith.normaliser.service.NormalisationService;
import com.logsmith.parser.model.LogWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class LogConsumer {

    private final CachedProfileService cachedProfileService;
    private final NormalisationService normalisationService;
    private final KafkaTemplate<String, Map<String, Object>> kafkaTemplate;
    private final NormaliserMetrics metrics;

    @Value("${logsmith.normaliser.dlq-topic:logs.dlq.normaliser}")
    private String dlqTopic;

    @KafkaListener(
        topicPattern = "logs\\.raw\\..*",
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(ConsumerRecord<String, LogWrapper> record, Acknowledgment ack) {
        LogWrapper wrapper = record.value();
        try {
            if (wrapper.getParserProfileId() == null) {
                log.warn("No parserProfileId on record from topic={} partition={} offset={}",
                        record.topic(), record.partition(), record.offset());
                metrics.recordError("unknown_profile");
                sendToDlq(record, "Missing parserProfileId");
                ack.acknowledge();
                return;
            }

            Optional<ParserProfileDto> profile = cachedProfileService.getProfile(wrapper.getParserProfileId());
            if (profile.isEmpty()) {
                log.warn("Profile not found for id={}", wrapper.getParserProfileId());
                metrics.recordError("unknown_profile");
                sendToDlq(record, "Parser profile not found: " + wrapper.getParserProfileId());
                ack.acknowledge();
                return;
            }

            Map<String, Object> normalised = normalisationService.normalise(wrapper, profile.get());

            String outputTopic = "logs.normalised." + wrapper.getTenantId() + "." + wrapper.getServiceId();
            kafkaTemplate.send(outputTopic, normalised).get();

            metrics.recordProcessed();
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Failed to normalise record from topic={} partition={} offset={}: {}",
                    record.topic(), record.partition(), record.offset(), e.getMessage(), e);
            metrics.recordError(classifyError(e));
            sendToDlq(record, e.getMessage());
            ack.acknowledge();
        }
    }

    private static String classifyError(Exception e) {
        String msg = e.getMessage();
        if (msg == null) {
            return "unknown";
        }
        String lower = msg.toLowerCase();
        if (lower.contains("grok") || lower.contains("parse") || lower.contains("mismatch")) {
            return "grok_mismatch";
        }
        if (lower.contains("timeout") || lower.contains("timed out")) {
            return "timeout";
        }
        if (lower.contains("redact")) {
            return "redaction_fail";
        }
        return "unknown";
    }

    private void sendToDlq(ConsumerRecord<String, LogWrapper> record, String errorReason) {
        try {
            LogWrapper wrapper = record.value();
            Map<String, Object> dlqMessage = new LinkedHashMap<>();
            dlqMessage.put("originalTopic", record.topic());
            dlqMessage.put("partition", record.partition());
            dlqMessage.put("offset", record.offset());
            dlqMessage.put("tenantId", wrapper.getTenantId());
            dlqMessage.put("serviceId", wrapper.getServiceId());
            dlqMessage.put("parserProfileId", wrapper.getParserProfileId());
            dlqMessage.put("payload", wrapper.getPayload());
            dlqMessage.put("error", errorReason);

            kafkaTemplate.send(dlqTopic, dlqMessage).get();
        } catch (Exception e) {
            log.error("Failed to send to DLQ: {}", e.getMessage(), e);
        }
    }
}

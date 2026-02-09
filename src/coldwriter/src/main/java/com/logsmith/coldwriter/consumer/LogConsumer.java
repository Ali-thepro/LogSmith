package com.logsmith.coldwriter.consumer;

import com.logsmith.coldwriter.dto.LogMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import org.springframework.beans.factory.annotation.Value;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/**
 * Consumes log messages from ingest (Kafka topics logs.raw.&lt;serviceId&gt;) and writes each to MinIO.
 */
@Component
@Slf4j
public class LogConsumer {

    private final S3Client s3Client;
    private final String bucket;

    public LogConsumer(S3Client s3Client, @Value("${logsmith.storage.bucket}") String bucket) {
        this.s3Client = s3Client;
        this.bucket = bucket;
    }

    @KafkaListener(topicPattern = "logs\\.raw\\..*")
    //Injects the name of the Kafka topic that this message was received from
    public void consume(
            @Payload LogMessage message,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) {
        if (message == null || message.getServiceId() == null) {
            log.warn("Ignoring message with null serviceId from topic {}", topic);
            return;
        }

        String serviceId = topic.substring("logs.raw.".length()); // get serviceId from topic name
        String key = "raw/" + serviceId + "/" + UUID.randomUUID() + ".ndjson";
        //String line = message.getPayload() != null ? message.getPayload().toString() : "";
        String line = "/cold/" + serviceId + "/" + LocalDate.now().getYear() + "/" + LocalDate.now().getMonthValue() + "/" + LocalDate.now().getDayOfMonth() + "/" + LocalTime.now().getHour() + ".ndjson.gz";

        try {
            s3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .contentType("application/x-ndjson")
                            .build(),
                    RequestBody.fromString(line)
            );
            log.debug("Wrote log to {} (topic {})", key, topic);
        } catch (Exception e) {
            log.error("Failed to write log to MinIO: key={}, topic={}", key, topic, e);
        }
    }
}

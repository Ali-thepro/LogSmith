package com.logsmith.ingest;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.ConfluentKafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.testcontainers.shaded.org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@AutoConfigureTestRestTemplate
@Import(TestSecurityConfig.class)
class LogIngestControllerIntegrationTest {

    @Container
    static ConfluentKafkaContainer kafka =
            new ConfluentKafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.8.0"));

    @DynamicPropertySource
    static void registerKafkaProps(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("spring.kafka.producer.bootstrap-servers", kafka::getBootstrapServers);
        registry.add("spring.kafka.consumer.bootstrap-servers", kafka::getBootstrapServers);
    }

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;


    private static final UUID TEST_SERVICE_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID TEST_PARSER_PROFILE_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID TEST_TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final String TOPIC = "logs.raw." + TEST_TENANT_ID + "." + TEST_SERVICE_ID;

    @Test
    void ingestJsonLogs_SentToKafka_ConsumerReceivesIt() throws InterruptedException {
        // 1. Send log first so the topic exists when consumer subscribes
        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("log", "Integration test log message");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-TENANT-ID",TEST_TENANT_ID.toString());
        headers.set("X-PARSER-PROFILE-ID",TEST_PARSER_PROFILE_ID.toString());
        headers.set("X-SERVICE-ID", TEST_SERVICE_ID.toString());

        HttpEntity<List<Map<String, Object>>> request = new HttpEntity<>(List.of(logEntry), headers);
        ResponseEntity<Void> response = restTemplate.postForEntity(
                "http://localhost:" + port + "/ingest", request, Void.class);
        assertThat(response.getStatusCode().is2xxSuccessful())
                .as("Expected 2xx but got %s", response.getStatusCode())
                .isTrue();

        // 2. Then start consumer (topic exists, then the message is already in Kafka)
        TestConsumer consumer = createConsumer();
        Thread consumerThread = new Thread(consumer);
        consumerThread.start();

        await().atMost(15, SECONDS).until(() -> !consumer.getMessageHistory().isEmpty());

        consumer.stop();
        consumerThread.join(2000);

        assertThat(consumer.getMessageHistory()).hasSize(1);
        String message = consumer.getMessageHistory().get(0);
        assertThat(message).contains(TEST_SERVICE_ID.toString());
        assertThat(message).contains("Integration test log message");
    }

    private TestConsumer createConsumer() {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "integration-test-consumer-" + System.currentTimeMillis());
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props);
        consumer.subscribe(List.of(TOPIC));

        return new TestConsumer(consumer);
    }

    static class TestConsumer implements Runnable {
        private final KafkaConsumer<String, String> consumer;
        private final CopyOnWriteArrayList<String> messageHistory = new CopyOnWriteArrayList<>();
        private volatile boolean running = true;

        TestConsumer(KafkaConsumer<String, String> consumer) {
            this.consumer = consumer;
        }

        @Override
        public void run() {
            try {
                while (running) {
                    var records = consumer.poll(Duration.ofMillis(100));
                    records.forEach(record -> messageHistory.add(record.value()));
                }
            } finally {
                consumer.close();
            }
        }

        List<String> getMessageHistory() {
            return messageHistory;
        }

        void stop() {
            running = false;
        }
    }
}

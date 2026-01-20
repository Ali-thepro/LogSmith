package com.logsmith.ingest;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
// Correct import for TestRestTemplate in Spring Boot 4
import org.springframework.boot.resttestclient.TestRestTemplate;
// REQUIRED annotation to create the TestRestTemplate bean
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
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
import java.util.concurrent.CopyOnWriteArrayList;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.testcontainers.shaded.org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@AutoConfigureTestRestTemplate // <--- THIS IS THE FIX
class LogIngestControllerIntegrationTest {

    @Container
    static ConfluentKafkaContainer kafka =
            new ConfluentKafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.6.1"));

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

    @Test
    void ingestJsonLogs_SentToKafka_ConsumerReceivesIt() throws InterruptedException {
        TestConsumer consumer = createConsumer();
        Thread consumerThread = new Thread(consumer);
        consumerThread.start();

        Map<String, Object> logEntry = new HashMap<>();
        logEntry.put("log", "Integration test log message");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<List<Map<String, Object>>> request = new HttpEntity<>(List.of(logEntry), headers);

        ResponseEntity<Void> response = restTemplate.postForEntity(
                "http://localhost:" + port + "/ingest", request, Void.class);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();

        await().atMost(10, SECONDS).until(() -> !consumer.getMessageHistory().isEmpty());

        consumer.stop();
        consumerThread.join();

        assertThat(consumer.getMessageHistory())
                .hasSize(1)
                .contains("{\"tenantId\":\"admin\",\"payload\":\"Integration test log message\"}"); // Expecting JSON serialization of LogWrapper

        System.out.println("Messages received by Kafka consumer: " + consumer.getMessageHistory());
    }

    private TestConsumer createConsumer() {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "integration-test-consumer");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props);
        consumer.subscribe(List.of("logs.raw"));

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
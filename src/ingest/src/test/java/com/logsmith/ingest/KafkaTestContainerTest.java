package com.logsmith.ingest;

//Credit: https://github.com/sparrowV/youtube/blob/master/kafka-testcontainers/src/test/java/ge/odvali/KafkaTestContainerTest.java
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.LongDeserializer;
import org.apache.kafka.common.serialization.LongSerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.ConfluentKafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.testcontainers.shaded.org.awaitility.Awaitility.await;
import static org.testcontainers.shaded.org.hamcrest.MatcherAssert.assertThat;

@Testcontainers
public class KafkaTestContainerTest {

    @Container
    static ConfluentKafkaContainer kafka =
            new ConfluentKafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.6.1"));

    @Test
    void simpleKafkaTest() {
        TestProducer producer = createProducer();
        TestConsumer consumer = createConsumer();

        Thread thread = new Thread(consumer);
        thread.start();

        producer.send();

        await().atMost(10, SECONDS).until(() -> !consumer.getMessageHistory().isEmpty());
        System.out.println("Messages received by consumer: " + consumer.getMessageHistory());


        consumer.stop();

        assertThat(consumer.getMessageHistory()).hasSize(1)
                .contains("Hello Testcontainers");
    }

    private TestProducer createProducer() {
        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        props.put(ProducerConfig.CLIENT_ID_CONFIG, "test-producer");
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, LongSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        return new TestProducer(new KafkaProducer<>(props), "test-topic");
    }

    private TestConsumer createConsumer() {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "test-consumer");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, LongDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        KafkaConsumer<Long, String> consumer = new KafkaConsumer<>(props);
        consumer.subscribe(List.of("test-topic"));
        return new TestConsumer(consumer);
    }

    static class TestProducer {
        private final KafkaProducer<Long, String> producer;
        private final String topic;

        TestProducer(KafkaProducer<Long, String> producer, String topic) {
            this.producer = producer;
            this.topic = topic;
        }

        void send() {
            producer.send(new org.apache.kafka.clients.producer.ProducerRecord<>(topic, "Hello Testcontainers"));
            producer.flush();
        }
    }

    static class TestConsumer implements Runnable {
        private final KafkaConsumer<Long, String> consumer;
        private final CopyOnWriteArrayList<String> messageHistory = new CopyOnWriteArrayList<>();
        private volatile boolean running = true;

        TestConsumer(KafkaConsumer<Long, String> consumer) {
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

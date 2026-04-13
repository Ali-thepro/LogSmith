package com.logsmith.search.livetail;

import com.logsmith.search.config.LiveTailKafkaConfig;
import com.logsmith.search.config.LiveTailProperties;
import com.logsmith.search.dto.livetail.LiveTailRequest;
import com.logsmith.search.service.LiveTailService;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyEmitter;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.ConfluentKafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static java.util.concurrent.TimeUnit.SECONDS;

@Testcontainers
class LiveTailIntegrationTest {

    @Container
    static ConfluentKafkaContainer kafka =
            new ConfluentKafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.8.0"));

    private static final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    private LiveTailKafkaConfig kafkaConfig() {
        try {
            LiveTailKafkaConfig cfg = new LiveTailKafkaConfig();
            setField(cfg, "bootstrapServers", kafka.getBootstrapServers());
            return cfg;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Builds a session with a RecordingSseEmitter wired in up-front (no reflection race with
     * the virtual-thread runner).
     */
    private RecordingSession buildSession(
            String tenantId,
            String serviceId,
            String userId,
            LiveTailRequest request,
            LiveTailProperties props,
            Instant tokenExpiresAt
    ) {
        String topic = "logs.normalised." + tenantId + "." + serviceId;
        UUID sessionId = UUID.randomUUID();
        Map<String, Object> consumerProps = kafkaConfig().buildEphemeralConsumerProps(tenantId, serviceId, sessionId);
        KafkaConsumer<String, Map<String, Object>> consumer = new KafkaConsumer<>(consumerProps);

        LiveTailMatcher matcher = new LiveTailMatcher(request.query(), request.levels(), request.fieldFilters());
        LiveTailSampler sampler = new LiveTailSampler(props.targetRatePerSec());

        RecordingSseEmitter recorder = new RecordingSseEmitter();

        LiveTailSession session = new LiveTailSession(
                sessionId,
                tenantId,
                serviceId,
                userId,
                topic,
                recorder,
                consumer,
                matcher,
                sampler,
                props.bufferSize(),
                props.heartbeatIntervalSec(),
                props.idleTimeoutMin(),
                props.idleTimeoutMin(),
                props.tokenExpiryGraceSec(),
                tokenExpiresAt,
                s -> {}
        );

        executor.submit(session::run);
        return new RecordingSession(session, recorder);
    }

    @Test
    void matchingLogsFlowFromKafkaToEmitter() throws Exception {
        LiveTailProperties props = new LiveTailProperties(10, 3, 10_000, 1000, 30, 15, 30);
        String tenantId = "tenantA";
        String serviceId = "svc-a";
        String topic = "logs.normalised." + tenantId + "." + serviceId;

        RecordingSession open = buildSession(tenantId, serviceId, "userA",
                new LiveTailRequest(serviceId, "refused", List.of("ERROR"), List.of()),
                props, null);

        Thread.sleep(1500);

        try (KafkaProducer<String, Map<String, Object>> producer = createProducer()) {
            producer.send(new ProducerRecord<>(topic, null, message("ERROR", "connection refused", serviceId)));
            producer.send(new ProducerRecord<>(topic, null, message("INFO", "nothing to see here", serviceId)));
            producer.send(new ProducerRecord<>(topic, null, message("ERROR", "refused payment", serviceId)));
            producer.flush();
        }

        await().atMost(30, SECONDS).until(() -> open.recorder.count("log") >= 2);
        assertThat(open.recorder.count("log")).isEqualTo(2);
        assertThat(open.recorder.count("ready")).isEqualTo(1);

        open.session.close("test-done");
    }

    @Test
    void sidechannelQueryUpdateAppliesWithoutReconnect() throws Exception {
        LiveTailProperties props = new LiveTailProperties(10, 3, 10_000, 1000, 30, 15, 30);
        String tenantId = "tenantB";
        String serviceId = "svc-b";
        String topic = "logs.normalised." + tenantId + "." + serviceId;

        RecordingSession open = buildSession(tenantId, serviceId, "userB",
                new LiveTailRequest(serviceId, "apple", List.of(), List.of()),
                props, null);

        Thread.sleep(1500);

        try (KafkaProducer<String, Map<String, Object>> producer = createProducer()) {
            producer.send(new ProducerRecord<>(topic, null, message("INFO", "apple pie", serviceId)));
            producer.send(new ProducerRecord<>(topic, null, message("INFO", "banana bread", serviceId)));
            producer.flush();
            Thread.sleep(2000);

            open.session.updateQuery("banana", List.of(), List.of());
            Thread.sleep(500);

            producer.send(new ProducerRecord<>(topic, null, message("INFO", "apple cake", serviceId)));
            producer.send(new ProducerRecord<>(topic, null, message("INFO", "banana split", serviceId)));
            producer.flush();
        }

        await().atMost(30, SECONDS).until(() -> open.recorder.count("log") >= 2);
        assertThat(open.recorder.count("log")).isEqualTo(2);

        open.session.close("test-done");
    }

    @Test
    void concurrencyCapRejectsOverLimit() {
        LiveTailProperties tightProps = new LiveTailProperties(1, 1, 200, 1000, 30, 15, 30);
        LiveTailConcurrencyGuard guard = new LiveTailConcurrencyGuard(tightProps);
        LiveTailService svc = new LiveTailService(kafkaConfig(), guard, tightProps,
                Executors.newVirtualThreadPerTaskExecutor());

        LiveTailRequest req = new LiveTailRequest("svc-cap", null, List.of(), List.of());
        LiveTailService.OpenResult first = svc.open(req, "tenantCap", "tenantCap", "userCap", null);
        assertThat(first).isInstanceOf(LiveTailService.OpenResult.Success.class);

        LiveTailService.OpenResult second = svc.open(req, "tenantCap", "tenantCap", "userCap", null);
        assertThat(second).isInstanceOf(LiveTailService.OpenResult.CapExceeded.class);

        ((LiveTailService.OpenResult.Success) first).session().close("cleanup");
    }

    @Test
    void tokenExpiryClosesStream() throws Exception {
        LiveTailProperties props = new LiveTailProperties(10, 3, 10_000, 1000, 30, 15, 5);
        String tenantId = "tenantC";
        String serviceId = "svc-c";
        Instant expiresAt = Instant.now().plusSeconds(7);

        RecordingSession open = buildSession(tenantId, serviceId, "userC",
                new LiveTailRequest(serviceId, null, List.of(), List.of()),
                props, expiresAt);

        await().atMost(30, SECONDS).until(() -> open.recorder.count("auth-expiring") > 0);
        assertThat(open.recorder.count("auth-expiring")).isGreaterThan(0);
    }

    private KafkaProducer<String, Map<String, Object>> createProducer() {
        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JacksonJsonSerializer.class.getName());
        props.put(JacksonJsonSerializer.ADD_TYPE_INFO_HEADERS, false);
        return new KafkaProducer<>(props);
    }

    private Map<String, Object> message(String level, String text, String service) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("timestamp", Instant.now().toString());
        msg.put("level", level);
        msg.put("message", text);
        msg.put("raw", level + " " + text);
        msg.put("service", service);
        return msg;
    }

    private static void setField(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    record RecordingSession(LiveTailSession session, RecordingSseEmitter recorder) {}

    /**
     * Drop-in SseEmitter subclass that captures events in-memory. All Spring MVC
     * callbacks (onCompletion/onError/onTimeout) are registered before run() starts,
     * so we must override them too.
     */
    static class RecordingSseEmitter extends SseEmitter {
        final List<String> eventNames = new CopyOnWriteArrayList<>();
        final List<Object> dataObjects = new CopyOnWriteArrayList<>();

        RecordingSseEmitter() { super(0L); }

        @Override
        public void send(Object object) {
            dataObjects.add(object);
        }

        @Override
        public void send(Object object, MediaType mediaType) {
            dataObjects.add(object);
        }

        @Override
        public synchronized void send(SseEventBuilder builder) {
            String eventName = null;
            Object payload = null;
            for (ResponseBodyEmitter.DataWithMediaType item : builder.build()) {
                Object data = item.getData();
                if (data instanceof String s) {
                    int idx = s.indexOf("event:");
                    if (idx >= 0) {
                        int end = s.indexOf('\n', idx);
                        int stop = end < 0 ? s.length() : end;
                        eventName = s.substring(idx + "event:".length(), stop).trim();
                    }
                } else {
                    payload = data;
                }
            }
            if (eventName == null) eventName = "comment";
            eventNames.add(eventName);
            if (payload != null) dataObjects.add(payload);
        }

        @Override public void complete() { /* no-op */ }
        @Override public void completeWithError(Throwable ex) { /* no-op */ }
        @Override public void onCompletion(Runnable callback) { /* no-op */ }
        @Override public void onError(java.util.function.Consumer<Throwable> callback) { /* no-op */ }
        @Override public void onTimeout(Runnable callback) { /* no-op */ }

        int count(String eventName) {
            int c = 0;
            for (String n : eventNames) if (eventName.equals(n)) c++;
            return c;
        }
    }
}

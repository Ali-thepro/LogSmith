package com.logsmith.search.livetail;

import com.logsmith.search.dto.livetail.FieldFilter;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.errors.InterruptException;
import org.apache.kafka.common.errors.WakeupException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Per-connection live tail state and poll loop. Runs on a virtual thread.
 * Wires together Kafka consumer, matcher, sampler, ring buffer, circuit breaker, and SSE emitter.
 */
@Slf4j
public class LiveTailSession {

    @Getter
    private final UUID sessionId;
    @Getter
    private final String tenantId;
    @Getter
    private final String serviceId;
    @Getter
    private final String userId;
    private final String topic;
    private final SseEmitter emitter;
    private final KafkaConsumer<String, Map<String, Object>> consumer;
    private final LiveTailMatcher matcher;
    private final LiveTailSampler sampler;
    private final int bufferSize;
    private final int heartbeatIntervalSec;
    private final long idleTimeoutMillis;
    private final long backendMaxMillis;
    private final long tokenExpiryGraceMillis;
    private final Instant tokenExpiresAt;
    private final Consumer<LiveTailSession> onClose;

    private final BlockingQueue<LogRecord> buffer;
    private final AtomicLong droppedOverflow = new AtomicLong(0);
    private final AtomicLong emittedCount = new AtomicLong(0);
    private final AtomicLong droppedSinceReport = new AtomicLong(0);
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final AtomicReference<Instant> lastInteraction = new AtomicReference<>(Instant.now());
    private final Instant createdAt = Instant.now();

    private final CircuitBreaker circuitBreaker;

    public LiveTailSession(
            UUID sessionId,
            String tenantId,
            String serviceId,
            String userId,
            String topic,
            SseEmitter emitter,
            KafkaConsumer<String, Map<String, Object>> consumer,
            LiveTailMatcher matcher,
            LiveTailSampler sampler,
            int bufferSize,
            int heartbeatIntervalSec,
            int idleTimeoutMin,
            int backendMaxMin,
            int tokenExpiryGraceSec,
            Instant tokenExpiresAt,
            Consumer<LiveTailSession> onClose
    ) {
        this.sessionId = sessionId;
        this.tenantId = tenantId;
        this.serviceId = serviceId;
        this.userId = userId;
        this.topic = topic;
        this.emitter = emitter;
        this.consumer = consumer;
        this.matcher = matcher;
        this.sampler = sampler;
        this.bufferSize = bufferSize;
        this.heartbeatIntervalSec = heartbeatIntervalSec;
        this.idleTimeoutMillis = Duration.ofMinutes(idleTimeoutMin).toMillis();
        this.backendMaxMillis = Duration.ofMinutes(backendMaxMin).toMillis();
        this.tokenExpiryGraceMillis = Duration.ofSeconds(tokenExpiryGraceSec).toMillis();
        this.tokenExpiresAt = tokenExpiresAt;
        this.onClose = onClose;
        this.buffer = new ArrayBlockingQueue<>(bufferSize);

        this.circuitBreaker = CircuitBreaker.of("livetail-poll-" + sessionId, CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(10)
                .minimumNumberOfCalls(5)
                .failureRateThreshold(50f)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .recordExceptions(org.apache.kafka.common.KafkaException.class,
                        java.util.concurrent.TimeoutException.class,
                        IOException.class)
                .build());
    }

    public void updateQuery(String query, List<String> levels, List<FieldFilter> fieldFilters) {
        matcher.updateState(query, levels, fieldFilters);
    }

    public void noteInteraction() {
        lastInteraction.set(Instant.now());
    }

    public void run() {
        try {
            sendReady();
            consumer.subscribe(Collections.singletonList(topic));

            long lastHeartbeatMillis = System.currentTimeMillis();
            long lastFlushMillis = System.currentTimeMillis();
            long lastDroppedFlushMillis = System.currentTimeMillis();
            boolean wasSampling = false;

            while (running.get() && !Thread.currentThread().isInterrupted()) {
                ConsumerRecords<String, Map<String, Object>> records;
                try {
                    records = circuitBreaker.executeCallable(() -> consumer.poll(Duration.ofMillis(200)));
                } catch (WakeupException | InterruptException ie) {
                    log.debug("Session {} shutdown signal", sessionId);
                    break;
                } catch (Exception e) {
                    log.warn("Session {} poll failure: {}", sessionId, e.getMessage());
                    if (circuitBreaker.getState() == CircuitBreaker.State.OPEN) {
                        emitEvent("error", Map.of(
                                "reason", "kafka-unavailable",
                                "message", "Live tail consumer lost connection to Kafka"));
                        break;
                    }
                    continue;
                }

                for (ConsumerRecord<String, Map<String, Object>> record : records) {
                    Map<String, Object> value = record.value();
                    if (value == null) continue;

                    if (!matcher.matches(value)) continue;
                    if (!sampler.shouldEmit()) continue;

                    LogRecord logRec = toLogRecord(record);
                    if (!buffer.offer(logRec)) {
                        buffer.poll();
                        buffer.offer(logRec);
                        droppedOverflow.incrementAndGet();
                        droppedSinceReport.incrementAndGet();
                    }
                }

                long now = System.currentTimeMillis();

                if (now - lastFlushMillis >= 200) {
                    flushBuffer();
                    lastFlushMillis = now;
                }

                if (now - lastDroppedFlushMillis >= 1000) {
                    sampler.tick();
                    boolean isSamplingNow = sampler.isSampling();
                    if (isSamplingNow || wasSampling) {
                        LiveTailSampler.Snapshot snap = sampler.snapshot();
                        log.info("livetail.session.sampling sessionId={} rawRate={} emittedRate={} probability={}",
                                sessionId, snap.rawRate(), snap.emittedRate(), snap.probability());
                    }
                    wasSampling = isSamplingNow;

                    long dropped = droppedSinceReport.getAndSet(0);
                    if (dropped > 0) {
                        log.info("livetail.session.dropped sessionId={} count={}", sessionId, dropped);
                    }
                    lastDroppedFlushMillis = now;
                }

                if (now - lastHeartbeatMillis >= heartbeatIntervalSec * 1000L) {
                    sendHeartbeat();
                    lastHeartbeatMillis = now;
                }

                if (tokenExpiresAt != null) {
                    long msToExpiry = tokenExpiresAt.toEpochMilli() - now;
                    if (msToExpiry <= tokenExpiryGraceMillis) {
                        emitEvent("auth-expiring", Map.of("reason", "token-expiring"));
                        break;
                    }
                }

                if (now - lastInteraction.get().toEpochMilli() >= idleTimeoutMillis) {
                    emitEvent("idle-timeout", Map.of());
                    break;
                }

                if (now - createdAt.toEpochMilli() >= backendMaxMillis) {
                    emitEvent("idle-timeout", Map.of());
                    break;
                }
            }
        } catch (Throwable t) {
            log.warn("Session {} terminated unexpectedly: {}", sessionId, t.getMessage());
        } finally {
            close("complete");
        }
    }

    public void close(String reason) {
        if (!closed.compareAndSet(false, true)) return;
        running.set(false);
        log.info("livetail.session.close sessionId={} tenantId={} serviceId={} userId={} reason={} durationMs={} emitted={} droppedOverflow={}",
                sessionId, tenantId, serviceId, userId, reason,
                System.currentTimeMillis() - createdAt.toEpochMilli(),
                emittedCount.get(), droppedOverflow.get());
        try {
            consumer.wakeup();
        } catch (Exception ignored) {}
        try {
            consumer.close(Duration.ofSeconds(2));
        } catch (Exception ignored) {}
        try {
            emitter.complete();
        } catch (Exception ignored) {}
        if (onClose != null) {
            try { onClose.accept(this); } catch (Exception ignored) {}
        }
    }

    private void flushBuffer() {
        LogRecord rec;
        while ((rec = buffer.poll()) != null) {
            try {
                emitter.send(SseEmitter.event().name("log")
                        .data(rec, org.springframework.http.MediaType.APPLICATION_JSON));
                emittedCount.incrementAndGet();
            } catch (IOException e) {
                log.debug("Session {} flush IO error: {}", sessionId, e.getMessage());
                running.set(false);
                return;
            } catch (Exception e) {
                log.debug("Session {} flush error: {}", sessionId, e.getMessage());
                running.set(false);
                return;
            }
        }
    }

    private void sendReady() throws IOException {
        emitter.send(SseEmitter.event()
                .name("ready")
                .data(Map.of("streamId", sessionId.toString()),
                        org.springframework.http.MediaType.APPLICATION_JSON));
    }

    private void sendHeartbeat() {
        try {
            emitter.send(SseEmitter.event().comment("ping"));
        } catch (Exception e) {
            log.debug("Session {} heartbeat failed: {}", sessionId, e.getMessage());
            running.set(false);
        }
    }

    private void emitEvent(String name, Object payload) {
        try {
            emitter.send(SseEmitter.event().name(name)
                    .data(payload, org.springframework.http.MediaType.APPLICATION_JSON));
        } catch (Exception e) {
            log.debug("Session {} emit {} failed: {}", sessionId, name, e.getMessage());
            running.set(false);
        }
    }

    private static LogRecord toLogRecord(ConsumerRecord<String, Map<String, Object>> record) {
        Map<String, Object> value = record.value();
        String id = record.partition() + ":" + record.offset();
        String timestamp = firstNonBlank(
                value.get("@timestamp"),
                value.get("timestamp"),
                value.get("ingested_at")
        );
        String level = asNullableString(value.get("level"));
        String message = firstNonBlank(
                value.get("message"),
                value.get("msg"),
                value.get("log")
        );
        String raw = firstNonBlank(
                value.get("raw"),
                value.get("payload"),
                value.get("line")
        );

        Map<String, Object> fields = new java.util.HashMap<>(value);
        fields.remove("@timestamp");
        fields.remove("timestamp");
        fields.remove("ingested_at");
        fields.remove("level");
        fields.remove("message");
        fields.remove("msg");
        fields.remove("log");
        fields.remove("raw");
        fields.remove("payload");
        fields.remove("line");

        return new LogRecord(id, timestamp, level, message, raw, fields);
    }

    private static String firstNonBlank(Object... values) {
        if (values == null) {
            return null;
        }
        for (Object v : values) {
            String s = asNullableString(v);
            if (s != null) {
                return s;
            }
        }
        return null;
    }

    private static String asNullableString(Object value) {
        if (value == null) {
            return null;
        }
        String s = String.valueOf(value).trim();
        return s.isEmpty() ? null : s;
    }

    public record LogRecord(
            String id,
            String timestamp,
            String level,
            String message,
            String raw,
            Map<String, Object> fields
    ) {}
}

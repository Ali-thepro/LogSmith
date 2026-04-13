package com.logsmith.search.service;

import com.logsmith.search.config.LiveTailKafkaConfig;
import com.logsmith.search.config.LiveTailProperties;
import com.logsmith.search.dto.livetail.LiveTailRequest;
import com.logsmith.search.livetail.LiveTailConcurrencyGuard;
import com.logsmith.search.livetail.LiveTailMatcher;
import com.logsmith.search.livetail.LiveTailSampler;
import com.logsmith.search.livetail.LiveTailSession;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;

@Slf4j
@Service
public class LiveTailService {

    private final LiveTailKafkaConfig kafkaConfig;
    private final LiveTailConcurrencyGuard concurrencyGuard;
    private final LiveTailProperties properties;
    private final ExecutorService executor;
    private final ConcurrentHashMap<UUID, LiveTailSession> sessions = new ConcurrentHashMap<>();

    public LiveTailService(
            LiveTailKafkaConfig kafkaConfig,
            LiveTailConcurrencyGuard concurrencyGuard,
            LiveTailProperties properties,
            @Qualifier("liveTailExecutor") ExecutorService executor
    ) {
        this.kafkaConfig = kafkaConfig;
        this.concurrencyGuard = concurrencyGuard;
        this.properties = properties;
        this.executor = executor;
    }

    public OpenResult open(LiveTailRequest request, String tenantId, String postgresTenantId, String userId, Instant tokenExpiresAt) {
        LiveTailConcurrencyGuard.AcquireResult acquire = concurrencyGuard.acquire(tenantId, request.serviceId(), userId);
        if (!acquire.success()) {
            return OpenResult.capExceeded(acquire);
        }

        UUID sessionId = UUID.randomUUID();
        String topic = "logs.normalised." + postgresTenantId + "." + request.serviceId();

        KafkaConsumer<String, Map<String, Object>> consumer = null;
        try {
            Map<String, Object> props = kafkaConfig.buildEphemeralConsumerProps(tenantId, request.serviceId(), sessionId);
            consumer = new KafkaConsumer<>(props);

            LiveTailMatcher matcher = new LiveTailMatcher(
                    request.query(), request.levels(), request.fieldFilters());
            LiveTailSampler sampler = new LiveTailSampler(properties.targetRatePerSec());

            SseEmitter emitter = new SseEmitter(0L);
            LiveTailSession session = new LiveTailSession(
                    sessionId,
                    tenantId,
                    request.serviceId(),
                    userId,
                    topic,
                    emitter,
                    consumer,
                    matcher,
                    sampler,
                    properties.bufferSize(),
                    properties.heartbeatIntervalSec(),
                    properties.idleTimeoutMin(),
                    properties.idleTimeoutMin(),
                    properties.tokenExpiryGraceSec(),
                    tokenExpiresAt,
                    closed -> {
                        sessions.remove(closed.getSessionId());
                        concurrencyGuard.release(acquire.permit());
                    }
            );

            emitter.onCompletion(() -> session.close("client-complete"));
            emitter.onTimeout(() -> session.close("timeout"));
            emitter.onError(t -> session.close("client-error"));

            sessions.put(sessionId, session);
            log.info("livetail.session.open sessionId={} tenantId={} serviceId={} userId={} topic={}",
                    sessionId, tenantId, request.serviceId(), userId, topic);

            executor.submit(() -> {
                try {
                    session.run();
                } catch (Throwable t) {
                    log.warn("livetail.session.run unexpected throw: {}", t.getMessage());
                    session.close("error");
                }
            });

            return OpenResult.success(session, emitter);
        } catch (Exception e) {
            log.warn("Failed to open live tail session: {}", e.getMessage());
            if (consumer != null) {
                try { consumer.close(); } catch (Exception ignored) {}
            }
            concurrencyGuard.release(acquire.permit());
            return OpenResult.error(e.getMessage());
        }
    }

    public LiveTailSession getSession(UUID sessionId) {
        return sessions.get(sessionId);
    }

    public int activeSessionCount() {
        return sessions.size();
    }

    public sealed interface OpenResult {

        static OpenResult success(LiveTailSession session, SseEmitter emitter) {
            return new Success(session, emitter);
        }

        static OpenResult capExceeded(LiveTailConcurrencyGuard.AcquireResult acquire) {
            return new CapExceeded(acquire.scope(), acquire.limit(), acquire.current());
        }

        static OpenResult error(String message) {
            return new Error(message);
        }

        record Success(LiveTailSession session, SseEmitter emitter) implements OpenResult {}
        record CapExceeded(String scope, int limit, int current) implements OpenResult {}
        record Error(String message) implements OpenResult {}
    }
}

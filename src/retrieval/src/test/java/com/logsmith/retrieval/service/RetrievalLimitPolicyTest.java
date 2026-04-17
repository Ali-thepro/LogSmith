package com.logsmith.retrieval.service;

import com.logsmith.retrieval.config.RetrievalProperties;
import com.logsmith.retrieval.exception.RetrievalApiException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RetrievalLimitPolicyTest {

    private final RetrievalProperties properties = new RetrievalProperties(
            new RetrievalProperties.Limits(1, 72, 7, 5_000_000L, 5_000_000L, 3, 20),
            new RetrievalProperties.S3("http://minio:9000", "us-east-1", "logsmith-archives", "logsmith", "logsmith", 2),
            new RetrievalProperties.Worker(5000, 500, 5, 3),
            new RetrievalProperties.Cleanup(60_000, 5, 10, 1),
            new RetrievalProperties.RetentionCleanup(false, 60_000, 10, 3, 500, 15_000, 1000)
    );
    private final RetrievalLimitPolicy policy = new RetrievalLimitPolicy(properties);

    @Test
    void shouldAcceptValidRequest() {
        Instant from = Instant.parse("2026-04-05T10:00:00Z");
        Instant to = Instant.parse("2026-04-06T10:00:00Z");
        assertThatCode(() -> policy.validateCreateRequest(from, to, 24, 1000L)).doesNotThrowAnyException();
    }

    @Test
    void shouldRejectInvalidTtl() {
        Instant from = Instant.parse("2026-04-05T10:00:00Z");
        Instant to = Instant.parse("2026-04-05T11:00:00Z");
        assertThatThrownBy(() -> policy.validateCreateRequest(from, to, 100, 1000L))
                .isInstanceOf(RetrievalApiException.class);
    }

    @Test
    void shouldRejectReversedRange() {
        Instant from = Instant.parse("2026-04-05T11:00:00Z");
        Instant to = Instant.parse("2026-04-05T10:00:00Z");
        assertThatThrownBy(() -> policy.validateCreateRequest(from, to, 1, 1000L))
                .isInstanceOf(RetrievalApiException.class);
    }
}

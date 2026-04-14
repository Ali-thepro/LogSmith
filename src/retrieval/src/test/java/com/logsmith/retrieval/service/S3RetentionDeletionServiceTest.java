package com.logsmith.retrieval.service;

import com.logsmith.retrieval.config.RetrievalProperties;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.s3.model.S3Exception;

import static org.assertj.core.api.Assertions.assertThat;

class S3RetentionDeletionServiceTest {

    @Test
    void shouldClassify5xxAsTransient() {
        S3Exception ex = (S3Exception) S3Exception.builder().statusCode(503).build();
        assertThat(S3RetentionDeletionService.isTransient(ex)).isTrue();
    }

    @Test
    void shouldClassify4xxAsNonTransientExcept429() {
        S3Exception throttled = (S3Exception) S3Exception.builder().statusCode(429).build();
        S3Exception badRequest = (S3Exception) S3Exception.builder().statusCode(400).build();
        assertThat(S3RetentionDeletionService.isTransient(throttled)).isTrue();
        assertThat(S3RetentionDeletionService.isTransient(badRequest)).isFalse();
    }

    @Test
    void retrievalPropertiesShouldHaveRetentionCleanupDefaults() {
        RetrievalProperties props = new RetrievalProperties(null, null, null, null, null);
        assertThat(props.retentionCleanup()).isNotNull();
        assertThat(props.retentionCleanup().enabled()).isFalse();
        assertThat(props.retentionCleanup().deleteBatchSize()).isGreaterThan(0);
    }
}

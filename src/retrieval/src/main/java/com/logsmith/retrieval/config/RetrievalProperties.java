package com.logsmith.retrieval.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "retrieval")
public record RetrievalProperties(
        Limits limits,
        S3 s3,
        Worker worker,
        Cleanup cleanup,
        RetentionCleanup retentionCleanup
) {
    public RetrievalProperties {
        limits = limits != null ? limits : new Limits(1, 72, 7, 5_000_000L, 5_000_000L, 3, 20);
        s3 = s3 != null ? s3 : new S3("http://minio:9000", "us-east-1", "logsmith-archives", "logsmith", "logsmith", 2);
        worker = worker != null ? worker : new Worker(5000L, 500, 5, 3);
        cleanup = cleanup != null ? cleanup : new Cleanup(60_000L, 5, 10, 1);
        retentionCleanup = retentionCleanup != null ? retentionCleanup : new RetentionCleanup(
                false,
                60_000L,
                10,
                3,
                500L,
                15_000L,
                1000
        );
    }

    public record Limits(
            int ttlHoursMin,
            int ttlHoursMax,
            int maxWindowDays,
            long maxRecordsDefault,
            long maxRecordsMax,
            int maxConcurrentRunningPerTenant,
            int maxConcurrentRunningGlobal
    ) {
    }

    public record S3(
            String endpoint,
            String region,
            String bucket,
            String accessKey,
            String secretKey,
            int timeSkewBufferHours
    ) {
    }

    public record Worker(
            long pollIntervalMs,
            int bulkBatchSize,
            int leaseTimeoutMinutes,
            int maxRetries
    ) {
    }

    public record Cleanup(
            long intervalMs,
            int retryIntervalMinutes,
            int maxDeleteRetries,
            int failedGraceHours
    ) {
    }

    public record RetentionCleanup(
            boolean enabled,
            long intervalMs,
            int globalConcurrency,
            int maxRetries,
            long backoffBaseMs,
            long backoffMaxMs,
            int deleteBatchSize
    ) {
    }
}

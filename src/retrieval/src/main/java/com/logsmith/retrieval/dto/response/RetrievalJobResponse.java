package com.logsmith.retrieval.dto.response;

import com.logsmith.retrieval.entity.RetrievalJobStatus;

import java.time.Instant;
import java.util.UUID;

public record RetrievalJobResponse(
        UUID jobId,
        UUID serviceId,
        String serviceName,
        RetrievalJobStatus status,
        Progress progress,
        String restoreIndex,
        Instant from,
        Instant to,
        int ttlHours,
        Instant createdAt,
        Instant expiresAt,
        boolean truncated,
        String errorMessage
) {
    public record Progress(long recordsScanned, long recordsMatched, long recordsIndexed) {
    }
}

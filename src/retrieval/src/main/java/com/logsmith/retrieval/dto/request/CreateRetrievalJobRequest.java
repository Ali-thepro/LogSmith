package com.logsmith.retrieval.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record CreateRetrievalJobRequest(
        @NotNull UUID serviceId,
        @NotNull Instant from,
        @NotNull Instant to,
        @NotNull Integer ttlHours,
        Long maxRecords
) {
}

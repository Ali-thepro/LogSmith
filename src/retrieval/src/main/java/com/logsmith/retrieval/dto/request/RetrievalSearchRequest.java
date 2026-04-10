package com.logsmith.retrieval.dto.request;

import java.time.Instant;

public record RetrievalSearchRequest(
        String query,
        Instant from,
        Instant to,
        Integer page,
        Integer size
) {
}

package com.logsmith.retrieval.dto.response;

import java.util.List;

public record RetrievalJobListResponse(
        List<RetrievalJobResponse> items,
        int page,
        int size,
        long total
) {
}

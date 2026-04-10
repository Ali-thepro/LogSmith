package com.logsmith.retrieval.dto.response;

import java.util.List;
import java.util.Map;

public record RetrievalSearchResponse(
        long total,
        int page,
        int size,
        List<Map<String, Object>> hits
) {
}

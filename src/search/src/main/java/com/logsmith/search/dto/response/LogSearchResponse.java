package com.logsmith.search.dto.response;

import java.util.List;

public record LogSearchResponse(
        List<LogEntry> hits,
        long totalHits,
        boolean hasMore,
        List<Object> searchAfter,
        long tookMs
) {}

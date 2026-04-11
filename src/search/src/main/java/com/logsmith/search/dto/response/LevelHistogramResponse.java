package com.logsmith.search.dto.response;

import java.time.Instant;
import java.util.List;

public record LevelHistogramResponse(
    List<LevelHistogramBucket> buckets,
    long totalCount
) {
    public record LevelHistogramBucket(
        Instant timestamp,
        String level,
        long count
    ) {}
}

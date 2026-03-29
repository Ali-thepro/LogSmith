package com.logsmith.search.dto.response;

import java.time.Instant;
import java.util.List;

public record HistogramResponse(List<HistogramBucket> buckets, long totalCount) {

    public record HistogramBucket(Instant timestamp, long count) {}
}

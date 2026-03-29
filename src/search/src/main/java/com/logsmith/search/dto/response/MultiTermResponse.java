package com.logsmith.search.dto.response;

import java.util.List;

public record MultiTermResponse(String groupBy, String subGroupBy, List<MultiTermBucket> buckets) {

    public record MultiTermBucket(String key, String subKey, long count) {}
}

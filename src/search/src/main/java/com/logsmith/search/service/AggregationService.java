package com.logsmith.search.service;

import com.logsmith.search.config.SearchProperties;
import com.logsmith.search.dto.request.AggregationRequest;
import com.logsmith.search.dto.response.*;
import com.logsmith.search.exception.ServiceUnavailableException;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch._types.aggregations.Aggregate;
import org.opensearch.client.opensearch._types.aggregations.DateHistogramBucket;
import org.opensearch.client.opensearch._types.aggregations.StringTermsBucket;
import org.opensearch.client.opensearch._types.query_dsl.Query;
import org.opensearch.client.opensearch.core.SearchResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AggregationService {

    private final OpenSearchClient openSearchClient;
    private final QueryBuilderService queryBuilderService;
    private final SearchTargetResolver searchTargetResolver;
    private final SearchProperties searchProperties;

    @CircuitBreaker(name = "opensearch-aggregations", fallbackMethod = "histogramFallback")
    @RateLimiter(name = "opensearch-aggregations")
    @Retry(name = "opensearch-aggregations")
    @Bulkhead(name = "opensearch-aggregations")
    public HistogramResponse histogram(AggregationRequest request, String interval) throws Exception {
        String tenantId = getPostgresTenantId();
        Instant[] range = resolveTimeRange(request);
        String indexName = searchTargetResolver.resolve(request.serviceId(), tenantId).indexName();
        Query query = queryBuilderService.buildAggregationQuery(request, tenantId, range[0], range[1]);

        SearchResponse<Void> response;
        try {
            response = openSearchClient.search(s -> s
                    .index(indexName)
                    .ignoreUnavailable(true)
                    .allowNoIndices(true)
                    .query(query)
                    .size(0)
                    .timeout(searchProperties.queryTimeoutSeconds() + "s")
                    .aggregations("log_histogram", a -> a
                            .dateHistogram(dh -> dh
                                    .field("@timestamp")
                                    .fixedInterval(fi -> fi.time(interval))
                                    .minDocCount(0)
                            )
                    ), Void.class);
        } catch (Exception e) {
            if (isIndexNotFound(e)) {
                return new HistogramResponse(List.of(), 0L);
            }
            throw e;
        }

        if (response.aggregations() == null || response.aggregations().get("log_histogram") == null) {
            return new HistogramResponse(List.of(), 0L);
        }

        List<DateHistogramBucket> buckets = response.aggregations()
                .get("log_histogram")
                .dateHistogram()
                .buckets()
                .array();

        List<HistogramResponse.HistogramBucket> result = buckets.stream()
                .map(b -> new HistogramResponse.HistogramBucket(
                        Instant.ofEpochMilli(b.key()),
                        b.docCount()
                ))
                .toList();

        long totalCount = result.stream().mapToLong(HistogramResponse.HistogramBucket::count).sum();
        return new HistogramResponse(result, totalCount);
    }

    @CircuitBreaker(name = "opensearch-aggregations", fallbackMethod = "levelHistogramFallback")
    @RateLimiter(name = "opensearch-aggregations")
    @Retry(name = "opensearch-aggregations")
    @Bulkhead(name = "opensearch-aggregations")
    public LevelHistogramResponse levelHistogram(AggregationRequest request, String interval) throws Exception {
        String tenantId = getPostgresTenantId();
        Instant[] range = resolveTimeRange(request);
        String indexName = searchTargetResolver.resolve(request.serviceId(), tenantId).indexName();
        Query query = queryBuilderService.buildAggregationQuery(request, tenantId, range[0], range[1]);

        SearchResponse<Void> response;
        try {
            response = openSearchClient.search(s -> s
                    .index(indexName)
                    .ignoreUnavailable(true)
                    .allowNoIndices(true)
                    .query(query)
                    .size(0)
                    .timeout(searchProperties.queryTimeoutSeconds() + "s")
                    .aggregations("log_histogram", a -> a
                            .dateHistogram(dh -> dh
                                    .field("@timestamp")
                                    .fixedInterval(fi -> fi.time(interval))
                                    .minDocCount(0)
                            )
                            .aggregations("level_breakdown", inner -> inner
                                    .terms(t -> t.field("level").size(10))
                            )
                    ), Void.class);
        } catch (Exception e) {
            if (isIndexNotFound(e)) {
                return new LevelHistogramResponse(List.of(), 0L);
            }
            throw e;
        }

        if (response.aggregations() == null || response.aggregations().get("log_histogram") == null) {
            return new LevelHistogramResponse(List.of(), 0L);
        }

        List<DateHistogramBucket> buckets = response.aggregations()
                .get("log_histogram")
                .dateHistogram()
                .buckets()
                .array();

        List<LevelHistogramResponse.LevelHistogramBucket> result = buckets.stream()
                .flatMap(b -> {
                    List<TermBucket> levelBuckets = extractTermsBuckets(
                            b.aggregations().get("level_breakdown"));
                    return levelBuckets.stream()
                            .map(lb -> new LevelHistogramResponse.LevelHistogramBucket(
                                    Instant.ofEpochMilli(b.key()),
                                    lb.key(),
                                    lb.docCount()
                            ));
                })
                .toList();

        long totalCount = result.stream().mapToLong(LevelHistogramResponse.LevelHistogramBucket::count).sum();
        return new LevelHistogramResponse(result, totalCount);
    }

    @CircuitBreaker(name = "opensearch-aggregations", fallbackMethod = "levelDistFallback")
    @RateLimiter(name = "opensearch-aggregations")
    @Retry(name = "opensearch-aggregations")
    @Bulkhead(name = "opensearch-aggregations")
    public LevelDistributionResponse levelDistribution(AggregationRequest request) throws Exception {
        String tenantId = getPostgresTenantId();
        Instant[] range = resolveTimeRange(request);
        String indexName = searchTargetResolver.resolve(request.serviceId(), tenantId).indexName();
        Query query = queryBuilderService.buildAggregationQuery(request, tenantId, range[0], range[1]);

        SearchResponse<Void> response;
        try {
            response = openSearchClient.search(s -> s
                    .index(indexName)
                    .ignoreUnavailable(true)
                    .allowNoIndices(true)
                    .query(query)
                    .size(0)
                    .timeout(searchProperties.queryTimeoutSeconds() + "s")
                    .aggregations("level_dist", a -> a
                            .terms(t -> t.field("level").size(20))
                    ), Void.class);
        } catch (Exception e) {
            if (isIndexNotFound(e)) {
                return new LevelDistributionResponse(new LinkedHashMap<>(), 0L);
            }
            throw e;
        }

        if (response.aggregations() == null || response.aggregations().get("level_dist") == null) {
            return new LevelDistributionResponse(new LinkedHashMap<>(), 0L);
        }

        List<TermBucket> buckets = extractTermsBuckets(
                response.aggregations().get("level_dist"));

        Map<String, Long> levels = new LinkedHashMap<>();
        long totalCount = 0;
        for (TermBucket bucket : buckets) {
            levels.put(bucket.key(), bucket.docCount());
            totalCount += bucket.docCount();
        }

        return new LevelDistributionResponse(levels, totalCount);
    }

    @CircuitBreaker(name = "opensearch-aggregations", fallbackMethod = "topValuesFallback")
    @RateLimiter(name = "opensearch-aggregations")
    @Retry(name = "opensearch-aggregations")
    @Bulkhead(name = "opensearch-aggregations")
    public TopValuesResponse topValues(AggregationRequest request, String field, int topN) throws Exception {
        String tenantId = getPostgresTenantId();
        Instant[] range = resolveTimeRange(request);
        String indexName = searchTargetResolver.resolve(request.serviceId(), tenantId).indexName();
        Query query = queryBuilderService.buildAggregationQuery(request, tenantId, range[0], range[1]);

        SearchResponse<Void> response;
        try {
            response = openSearchClient.search(s -> s
                    .index(indexName)
                    .ignoreUnavailable(true)
                    .allowNoIndices(true)
                    .query(query)
                    .size(0)
                    .timeout(searchProperties.queryTimeoutSeconds() + "s")
                    .aggregations("top_values", a -> a
                            .terms(t -> t.field(field).size(topN))
                    ), Void.class);
        } catch (Exception e) {
            if (isIndexNotFound(e)) {
                return new TopValuesResponse(field, List.of());
            }
            throw e;
        }

        if (response.aggregations() == null || response.aggregations().get("top_values") == null) {
            return new TopValuesResponse(field, List.of());
        }

        List<TermBucket> buckets = extractTermsBuckets(
                response.aggregations().get("top_values"));

        List<TopValuesResponse.ValueCount> values = buckets.stream()
                .map(b -> new TopValuesResponse.ValueCount(b.key(), b.docCount()))
                .toList();

        return new TopValuesResponse(field, values);
    }

    @CircuitBreaker(name = "opensearch-aggregations", fallbackMethod = "percentilesFallback")
    @RateLimiter(name = "opensearch-aggregations")
    @Retry(name = "opensearch-aggregations")
    @Bulkhead(name = "opensearch-aggregations")
    public PercentilesResponse percentiles(AggregationRequest request, String field) throws Exception {
        String tenantId = getPostgresTenantId();
        Instant[] range = resolveTimeRange(request);
        String indexName = searchTargetResolver.resolve(request.serviceId(), tenantId).indexName();
        Query query = queryBuilderService.buildAggregationQuery(request, tenantId, range[0], range[1]);

        SearchResponse<Void> response;
        try {
            response = openSearchClient.search(s -> s
                    .index(indexName)
                    .ignoreUnavailable(true)
                    .allowNoIndices(true)
                    .query(query)
                    .size(0)
                    .timeout(searchProperties.queryTimeoutSeconds() + "s")
                    .aggregations("percentiles", a -> a
                            .percentiles(p -> p
                                    .field(field)
                                    .percents(List.of(50.0, 75.0, 90.0, 95.0, 99.0))
                            )
                    ), Void.class);
        } catch (Exception e) {
            if (isIndexNotFound(e)) {
                return new PercentilesResponse(field, new LinkedHashMap<>());
            }
            throw e;
        }

        if (response.aggregations() == null || response.aggregations().get("percentiles") == null) {
            return new PercentilesResponse(field, new LinkedHashMap<>());
        }

        var pctAgg = response.aggregations()
                .get("percentiles")
                .tdigestPercentiles();

        Map<String, Double> percentiles = new LinkedHashMap<>();
        pctAgg.values().keyed().forEach((key, jsonData) -> {
            Double value = jsonData.to(Double.class);
            if (value != null && !Double.isNaN(value)) {
                percentiles.put("p" + key, value);
            }
        });

        return new PercentilesResponse(field, percentiles);
    }

    @CircuitBreaker(name = "opensearch-aggregations", fallbackMethod = "cardinalityFallback")
    @RateLimiter(name = "opensearch-aggregations")
    @Retry(name = "opensearch-aggregations")
    @Bulkhead(name = "opensearch-aggregations")
    public CardinalityResponse cardinality(AggregationRequest request, String field) throws Exception {
        String tenantId = getPostgresTenantId();
        Instant[] range = resolveTimeRange(request);
        String indexName = searchTargetResolver.resolve(request.serviceId(), tenantId).indexName();
        Query query = queryBuilderService.buildAggregationQuery(request, tenantId, range[0], range[1]);

        SearchResponse<Void> response;
        try {
            response = openSearchClient.search(s -> s
                    .index(indexName)
                    .ignoreUnavailable(true)
                    .allowNoIndices(true)
                    .query(query)
                    .size(0)
                    .timeout(searchProperties.queryTimeoutSeconds() + "s")
                    .aggregations("cardinality", a -> a
                            .cardinality(c -> c.field(field))
                    ), Void.class);
        } catch (Exception e) {
            if (isIndexNotFound(e)) {
                return new CardinalityResponse(field, 0L);
            }
            throw e;
        }

        if (response.aggregations() == null || response.aggregations().get("cardinality") == null) {
            return new CardinalityResponse(field, 0L);
        }

        long uniqueCount = response.aggregations()
                .get("cardinality")
                .cardinality()
                .value();

        return new CardinalityResponse(field, uniqueCount);
    }

    @CircuitBreaker(name = "opensearch-aggregations", fallbackMethod = "statsFallback")
    @RateLimiter(name = "opensearch-aggregations")
    @Retry(name = "opensearch-aggregations")
    @Bulkhead(name = "opensearch-aggregations")
    public StatsResponse stats(AggregationRequest request, String field) throws Exception {
        String tenantId = getPostgresTenantId();
        Instant[] range = resolveTimeRange(request);
        String indexName = searchTargetResolver.resolve(request.serviceId(), tenantId).indexName();
        Query query = queryBuilderService.buildAggregationQuery(request, tenantId, range[0], range[1]);

        SearchResponse<Void> response;
        try {
            response = openSearchClient.search(s -> s
                    .index(indexName)
                    .ignoreUnavailable(true)
                    .allowNoIndices(true)
                    .query(query)
                    .size(0)
                    .timeout(searchProperties.queryTimeoutSeconds() + "s")
                    .aggregations("stats", a -> a
                            .stats(st -> st.field(field))
                    ), Void.class);
        } catch (Exception e) {
            if (isIndexNotFound(e)) {
                return new StatsResponse(field, 0.0, 0.0, 0.0, 0.0, 0L);
            }
            throw e;
        }

        if (response.aggregations() == null || response.aggregations().get("stats") == null) {
            return new StatsResponse(field, 0.0, 0.0, 0.0, 0.0, 0L);
        }

        var statsAgg = response.aggregations()
                .get("stats")
                .stats();

        // If no data matched the query or field doesn't exist, return zeros
        if (statsAgg.count() == 0 || statsAgg.min() == null) {
            return new StatsResponse(field, 0.0, 0.0, 0.0, 0.0, 0L);
        }

        return new StatsResponse(field, statsAgg.min(), statsAgg.max(), statsAgg.avg(), statsAgg.sum(), statsAgg.count());
    }

    @CircuitBreaker(name = "opensearch-aggregations", fallbackMethod = "multiTermFallback")
    @RateLimiter(name = "opensearch-aggregations")
    @Retry(name = "opensearch-aggregations")
    @Bulkhead(name = "opensearch-aggregations")
    public MultiTermResponse multiTerm(AggregationRequest request, String groupBy, String subGroupBy) throws Exception {
        String tenantId = getPostgresTenantId();
        Instant[] range = resolveTimeRange(request);
        String indexName = searchTargetResolver.resolve(request.serviceId(), tenantId).indexName();
        Query query = queryBuilderService.buildAggregationQuery(request, tenantId, range[0], range[1]);

        SearchResponse<Void> response;
        try {
            response = openSearchClient.search(s -> s
                    .index(indexName)
                    .ignoreUnavailable(true)
                    .allowNoIndices(true)
                    .query(query)
                    .size(0)
                    .timeout(searchProperties.queryTimeoutSeconds() + "s")
                    .aggregations("outer", a -> a
                            .terms(t -> t.field(groupBy).size(20))
                            .aggregations("inner", inner -> inner
                                    .terms(t -> t.field(subGroupBy).size(10))
                            )
                    ), Void.class);
        } catch (Exception e) {
            if (isIndexNotFound(e)) {
                return new MultiTermResponse(groupBy, subGroupBy, List.of());
            }
            throw e;
        }

        if (response.aggregations() == null || response.aggregations().get("outer") == null) {
            return new MultiTermResponse(groupBy, subGroupBy, List.of());
        }

        List<TermBucket> outerBuckets = extractTermsBuckets(
                response.aggregations().get("outer"));

        List<MultiTermResponse.MultiTermBucket> result = outerBuckets.stream()
                .flatMap(outer -> {
                    List<TermBucket> innerBuckets = extractTermsBuckets(
                            outer.aggregations().get("inner"));
                    return innerBuckets.stream()
                            .map(inner -> new MultiTermResponse.MultiTermBucket(
                                    outer.key(),
                                    inner.key(),
                                    inner.docCount()
                            ));
                })
                .toList();

        return new MultiTermResponse(groupBy, subGroupBy, result);
    }

    record TermBucket(String key, long docCount, Map<String, Aggregate> aggregations) {}

    List<TermBucket> extractTermsBuckets(Aggregate aggregate) {
        if (aggregate == null) {
            return List.of();
        }
        if (aggregate.isSterms()) {
            return aggregate.sterms().buckets().array().stream()
                    .map(b -> new TermBucket(b.key(), b.docCount(), b.aggregations()))
                    .toList();
        } else if (aggregate.isLterms()) {
            return aggregate.lterms().buckets().array().stream()
                    .map(b -> {
                        // b.key() returns a LongTermsBucketKey tagged union with NO toString
                        // override — String.valueOf(b.key()) prints "LongTermsBucketKey@hex".
                        // Prefer the optional keyAsString, then the union's own JSON string,
                        // then the raw signed/unsigned variant value.
                        String key = b.keyAsString();
                        if (key == null || key.isBlank()) {
                            key = unwrapLongTermsKey(b.key());
                        }
                        return new TermBucket(key, b.docCount(), b.aggregations());
                    })
                    .toList();
        } else if (aggregate.isDterms()) {
            return aggregate.dterms().buckets().array().stream()
                    .map(b -> {
                        String key = b.keyAsString();
                        if (key == null || key.isBlank()) {
                            key = Double.toString(b.key());
                        }
                        return new TermBucket(key, b.docCount(), b.aggregations());
                    })
                    .toList();
        }
        log.warn("Unexpected terms aggregation variant: {} - returning empty bucket list",
                aggregate._kind() != null ? aggregate._kind() : "null");
        return List.of();
    }

    static String unwrapLongTermsKey(
            org.opensearch.client.opensearch._types.aggregations.LongTermsBucketKey key) {
        if (key == null) {
            return "";
        }
        if (key.isSigned()) {
            Long signed = key.signed();
            return signed == null ? "" : Long.toString(signed);
        }
        if (key.isUnsigned()) {
            String unsigned = key.unsigned();
            return unsigned == null ? "" : unsigned;
        }
        return "";
    }

    private String getPostgresTenantId() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                String tenantId = request.getHeader("X-Postgres-Tenant-Id");
                if (tenantId != null && !tenantId.isBlank()) {
                    return tenantId.trim();
                }
            }
        } catch (Exception e) {
            log.debug("Could not get postgres tenant ID from request header: {}", e.getMessage());
        }
        throw new ServiceUnavailableException("Postgres tenant ID not found in request");
    }

    private static boolean isIndexNotFound(Throwable t) {
        Throwable cur = t;
        while (cur != null) {
            String msg = cur.getMessage();
            if (msg != null && (msg.contains("index_not_found_exception")
                    || msg.contains("no such index"))) {
                return true;
            }
            cur = cur.getCause();
        }
        return false;
    }

    private Instant[] resolveTimeRange(AggregationRequest request) {
        Instant now = Instant.now();
        Instant from = request.from() != null ? request.from()
                : now.minusSeconds((long) searchProperties.defaultTimeRangeMinutes() * 60);
        Instant to = request.to() != null ? request.to() : now;
        return new Instant[]{from, to};
    }

    // Fallback methods
    private HistogramResponse histogramFallback(AggregationRequest r, String i, CallNotPermittedException e) {
        throw new ServiceUnavailableException("Aggregation temporarily unavailable");
    }
    private HistogramResponse histogramFallback(AggregationRequest r, String i, Exception e) {
        log.error("Histogram aggregation failed", e);
        throw new ServiceUnavailableException("Aggregation backend unavailable");
    }
    private LevelDistributionResponse levelDistFallback(AggregationRequest r, CallNotPermittedException e) {
        throw new ServiceUnavailableException("Aggregation temporarily unavailable");
    }
    private LevelDistributionResponse levelDistFallback(AggregationRequest r, Exception e) {
        log.error("Level distribution aggregation failed", e);
        throw new ServiceUnavailableException("Aggregation backend unavailable");
    }
    private TopValuesResponse topValuesFallback(AggregationRequest r, String f, int n, CallNotPermittedException e) {
        throw new ServiceUnavailableException("Aggregation temporarily unavailable");
    }
    private TopValuesResponse topValuesFallback(AggregationRequest r, String f, int n, Exception e) {
        log.error("Top values aggregation failed", e);
        throw new ServiceUnavailableException("Aggregation backend unavailable");
    }
    private PercentilesResponse percentilesFallback(AggregationRequest r, String f, CallNotPermittedException e) {
        throw new ServiceUnavailableException("Aggregation temporarily unavailable");
    }
    private PercentilesResponse percentilesFallback(AggregationRequest r, String f, Exception e) {
        log.error("Percentiles aggregation failed", e);
        throw new ServiceUnavailableException("Aggregation backend unavailable");
    }
    private CardinalityResponse cardinalityFallback(AggregationRequest r, String f, CallNotPermittedException e) {
        throw new ServiceUnavailableException("Aggregation temporarily unavailable");
    }
    private CardinalityResponse cardinalityFallback(AggregationRequest r, String f, Exception e) {
        log.error("Cardinality aggregation failed", e);
        throw new ServiceUnavailableException("Aggregation backend unavailable");
    }
    private StatsResponse statsFallback(AggregationRequest r, String f, CallNotPermittedException e) {
        throw new ServiceUnavailableException("Aggregation temporarily unavailable");
    }
    private StatsResponse statsFallback(AggregationRequest r, String f, Exception e) {
        log.error("Stats aggregation failed", e);
        throw new ServiceUnavailableException("Aggregation backend unavailable");
    }
    private MultiTermResponse multiTermFallback(AggregationRequest r, String g, String s, CallNotPermittedException e) {
        throw new ServiceUnavailableException("Aggregation temporarily unavailable");
    }
    private MultiTermResponse multiTermFallback(AggregationRequest r, String g, String s, Exception e) {
        log.error("Multi-term aggregation failed", e);
        throw new ServiceUnavailableException("Aggregation backend unavailable");
    }
    private LevelHistogramResponse levelHistogramFallback(AggregationRequest r, String i, CallNotPermittedException e) {
        throw new ServiceUnavailableException("Aggregation temporarily unavailable");
    }
    private LevelHistogramResponse levelHistogramFallback(AggregationRequest r, String i, Exception e) {
        log.error("Level histogram aggregation failed", e);
        throw new ServiceUnavailableException("Aggregation backend unavailable");
    }
}

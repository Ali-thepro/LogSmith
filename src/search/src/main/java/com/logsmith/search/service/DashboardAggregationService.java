package com.logsmith.search.service;

import com.logsmith.search.config.SearchProperties;
import com.logsmith.search.dto.response.DashboardVolumeResponse;
import com.logsmith.search.dto.response.ServicesSummaryResponse;
import com.logsmith.search.exception.ServiceUnavailableException;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.opensearch.client.json.JsonData;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch._types.FieldValue;
import org.opensearch.client.opensearch._types.aggregations.DateHistogramBucket;
import org.opensearch.client.opensearch._types.aggregations.FieldDateMath;
import org.opensearch.client.opensearch._types.aggregations.StringTermsBucket;
import org.opensearch.client.opensearch._types.query_dsl.Query;
import org.opensearch.client.opensearch.core.SearchResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cross-service dashboard aggregations over {@code logs-{tenantId}--*}.
 *
 * <p>Unlike per-service aggregations, these queries use a wildcard index so we
 * can roll up data across every service for the tenant, and they tolerate
 * missing indices (tenant with zero services still gets an empty response).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardAggregationService {

    private final OpenSearchClient openSearchClient;
    private final SearchProperties searchProperties;

    @CircuitBreaker(name = "opensearch-aggregations", fallbackMethod = "volumeFallback")
    @RateLimiter(name = "opensearch-aggregations")
    @Retry(name = "opensearch-aggregations")
    @Bulkhead(name = "opensearch-aggregations")
    public DashboardVolumeResponse volume(String interval) throws Exception {
        String tenantId = getPostgresTenantId();
        String index = "logs-" + tenantId + "--*";
        Instant now = Instant.now();
        Instant from = now.minus(24, ChronoUnit.HOURS);

        Query query = Query.of(q -> q.bool(b -> b
                .filter(f -> f.term(t -> t
                        .field("tenant_id")
                        .value(FieldValue.of(tenantId))))
                .filter(f -> f.range(r -> r
                        .field("@timestamp")
                        .gte(JsonData.of(from.toString()))
                        .lte(JsonData.of(now.toString()))))));

        // Outer: global date_histogram with extended_bounds covering the full 24h window so
        // every bucket timestamp is present even if no service has data at that minute.
        // Inner: terms on service_id so we can stack services at the *same* x-axis tick.
        SearchResponse<Void> response;
        try {
            final String fromExpr = from.toString();
            final String toExpr = now.toString();
            response = openSearchClient.search(s -> s
                    .index(index)
                    .ignoreUnavailable(true)
                    .allowNoIndices(true)
                    .query(query)
                    .size(0)
                    .timeout(searchProperties.queryTimeoutSeconds() + "s")
                    .aggregations("volume", a -> a
                            .dateHistogram(dh -> dh
                                    .field("@timestamp")
                                    .fixedInterval(fi -> fi.time(interval))
                                    .minDocCount(0)
                                    .extendedBounds(eb -> eb
                                            .min(FieldDateMath.of(m -> m.expr(fromExpr)))
                                            .max(FieldDateMath.of(m -> m.expr(toExpr)))))
                            .aggregations("by_service", inner -> inner
                                    .terms(t -> t.field("service_id").size(50)))
                    ), Void.class);
        } catch (Exception e) {
            if (isIndexNotFound(e)) {
                return new DashboardVolumeResponse(List.of());
            }
            throw e;
        }

        if (response.aggregations() == null || response.aggregations().get("volume") == null) {
            return new DashboardVolumeResponse(List.of());
        }

        List<DateHistogramBucket> dateBuckets = response.aggregations()
                .get("volume").dateHistogram().buckets().array();

        // Regroup date-first response into service-first series with aligned timestamps:
        // each service gets one bucket per outer date bucket (count 0 when absent). This
        // preserves the DashboardVolumeResponse shape the frontend already consumes and
        // lets echarts stack services correctly because every series shares x-values.
        Map<String, long[]> countsByService = new LinkedHashMap<>();
        List<Instant> timestamps = new ArrayList<>(dateBuckets.size());
        for (int i = 0; i < dateBuckets.size(); i++) {
            DateHistogramBucket db = dateBuckets.get(i);
            timestamps.add(Instant.ofEpochMilli(db.key()));
            var byService = db.aggregations().get("by_service");
            if (byService == null || !byService.isSterms()) {
                continue;
            }
            for (StringTermsBucket sb : byService.sterms().buckets().array()) {
                long[] slots = countsByService.computeIfAbsent(
                        sb.key(), k -> new long[dateBuckets.size()]);
                slots[i] = sb.docCount();
            }
        }

        List<DashboardVolumeResponse.ServiceSeries> series = new ArrayList<>(countsByService.size());
        for (Map.Entry<String, long[]> entry : countsByService.entrySet()) {
            long[] counts = entry.getValue();
            List<DashboardVolumeResponse.VolumeBucket> points = new ArrayList<>(counts.length);
            for (int i = 0; i < counts.length; i++) {
                points.add(new DashboardVolumeResponse.VolumeBucket(timestamps.get(i), counts[i]));
            }
            series.add(new DashboardVolumeResponse.ServiceSeries(entry.getKey(), points));
        }
        return new DashboardVolumeResponse(series);
    }

    @CircuitBreaker(name = "opensearch-aggregations", fallbackMethod = "summaryFallback")
    @RateLimiter(name = "opensearch-aggregations")
    @Retry(name = "opensearch-aggregations")
    @Bulkhead(name = "opensearch-aggregations")
    public ServicesSummaryResponse servicesSummary() throws Exception {
        String tenantId = getPostgresTenantId();
        String index = "logs-" + tenantId + "--*";
        Instant now = Instant.now();
        Instant from = now.minus(24, ChronoUnit.HOURS);

        Query query = Query.of(q -> q.bool(b -> b
                .filter(f -> f.term(t -> t
                        .field("tenant_id")
                        .value(FieldValue.of(tenantId))))
                .filter(f -> f.range(r -> r
                        .field("@timestamp")
                        .gte(JsonData.of(from.toString()))
                        .lte(JsonData.of(now.toString()))))));

        SearchResponse<Void> response;
        try {
            response = openSearchClient.search(s -> s
                    .index(index)
                    .ignoreUnavailable(true)
                    .allowNoIndices(true)
                    .query(query)
                    .size(0)
                    .timeout(searchProperties.queryTimeoutSeconds() + "s")
                    .aggregations("by_service", a -> a
                            .terms(t -> t.field("service_id").size(100))
                            .aggregations("last_seen", inner -> inner
                                    .max(m -> m.field("@timestamp")))
                    ), Void.class);
        } catch (Exception e) {
            if (isIndexNotFound(e)) {
                return new ServicesSummaryResponse(List.of());
            }
            throw e;
        }

        if (response.aggregations() == null || response.aggregations().get("by_service") == null) {
            return new ServicesSummaryResponse(List.of());
        }

        var outer = response.aggregations().get("by_service");
        List<ServicesSummaryResponse.ServiceSummary> summaries = new ArrayList<>();
        if (outer.isSterms()) {
            for (var bucket : outer.sterms().buckets().array()) {
                Double lastMs = bucket.aggregations().get("last_seen").max().value();
                Instant lastSeen = lastMs != null && !Double.isNaN(lastMs)
                        ? Instant.ofEpochMilli(lastMs.longValue())
                        : null;
                summaries.add(new ServicesSummaryResponse.ServiceSummary(
                        bucket.key(), bucket.docCount(), lastSeen));
            }
        }
        return new ServicesSummaryResponse(summaries);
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
            log.debug("Could not get postgres tenant ID: {}", e.getMessage());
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

    @SuppressWarnings("unused")
    private DashboardVolumeResponse volumeFallback(String interval, CallNotPermittedException e) {
        throw new ServiceUnavailableException("Dashboard temporarily unavailable");
    }

    @SuppressWarnings("unused")
    private DashboardVolumeResponse volumeFallback(String interval, Exception e) {
        log.error("Dashboard volume aggregation failed", e);
        throw new ServiceUnavailableException("Dashboard backend unavailable");
    }

    @SuppressWarnings("unused")
    private ServicesSummaryResponse summaryFallback(CallNotPermittedException e) {
        throw new ServiceUnavailableException("Dashboard temporarily unavailable");
    }

    @SuppressWarnings("unused")
    private ServicesSummaryResponse summaryFallback(Exception e) {
        log.error("Dashboard summary aggregation failed", e);
        throw new ServiceUnavailableException("Dashboard backend unavailable");
    }
}

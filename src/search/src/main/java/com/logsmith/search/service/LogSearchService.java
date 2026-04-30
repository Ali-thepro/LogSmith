package com.logsmith.search.service;

import com.logsmith.search.config.SearchProperties;
import com.logsmith.search.dto.request.LogSearchRequest;
import com.logsmith.search.dto.response.LogEntry;
import com.logsmith.search.dto.response.LogSearchResponse;
import com.logsmith.search.exception.ServiceUnavailableException;
import com.logsmith.search.metrics.SearchMetrics;
import com.logsmith.shared.security.TenantContextHolder;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch._types.FieldValue;
import org.opensearch.client.opensearch._types.SortOrder;
import org.opensearch.client.opensearch._types.query_dsl.Query;
import org.opensearch.client.opensearch.core.SearchResponse;
import org.opensearch.client.opensearch.core.search.Hit;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class LogSearchService {

    private final OpenSearchClient openSearchClient;
    private final QueryBuilderService queryBuilderService;
    private final SearchTargetResolver searchTargetResolver;
    private final SearchProperties searchProperties;
    private final SearchMetrics searchMetrics;

    @CircuitBreaker(name = "opensearch-search", fallbackMethod = "searchFallback")
    @RateLimiter(name = "opensearch-search")
    @Retry(name = "opensearch-search")
    @Bulkhead(name = "opensearch-search")
    public LogSearchResponse search(LogSearchRequest request) throws Exception {
        long start = System.nanoTime();
        try {
            return doSearch(request);
        } finally {
            searchMetrics.recordQuery("simple", System.nanoTime() - start);
        }
    }

    private LogSearchResponse doSearch(LogSearchRequest request) throws Exception {
        String postgresTenantId = getPostgresTenantId();
        LogSearchRequest resolved = applyDefaults(request);
        SearchTargetResolver.ResolvedSearchTarget target = searchTargetResolver.resolve(
                resolved.serviceId(),
                postgresTenantId
        );
        String indexName = target.indexName();
        Query query = queryBuilderService.buildSearchQuery(resolved, postgresTenantId);

        int size = resolved.size();
        String sortField = resolved.sortField();
        String sortOrder = resolved.sortOrder();

        SearchResponse<Map> response;
        try {
            response = openSearchClient.search(s -> {
                s.index(indexName)
                        .ignoreUnavailable(true)
                        .allowNoIndices(true)
                        .query(query)
                        .sort(sort -> sort.field(f -> f
                                .field(sortField)
                                .order("asc".equalsIgnoreCase(sortOrder) ? SortOrder.Asc : SortOrder.Desc)
                        ))
                        .sort(sort -> sort.field(f -> f
                                .field("_id")
                                .order(SortOrder.Asc)
                        ))
                        .size(size + 1)
                        .timeout(searchProperties.queryTimeoutSeconds() + "s");

                if (resolved.searchAfter() != null && !resolved.searchAfter().isEmpty()) {
                    s.searchAfter(resolved.searchAfter().stream()
                            .map(LogSearchService::objectToFieldValue)
                            .toList());
                }

                return s;
            }, Map.class);
        } catch (Exception e) {
            if (isIndexNotFound(e)) {
                log.debug("Index {} does not exist - returning empty search response", indexName);
                return emptySearchResponse();
            }
            throw e;
        }

        if (Boolean.TRUE.equals(response.timedOut())) {
            log.warn("Search query timed out for index {}", indexName);
        }

        List<Hit<Map>> hits = response.hits().hits();
        boolean hasMore = hits.size() > size;

        List<Hit<Map>> resultHits = hasMore ? hits.subList(0, size) : hits;

        List<LogEntry> entries = resultHits.stream()
                .map(this::mapHitToLogEntry)
                .toList();

        List<Object> nextSearchAfter = Collections.emptyList();
        if (!resultHits.isEmpty()) {
            Hit<Map> lastHit = resultHits.getLast();
            if (lastHit.sort() != null) {
                nextSearchAfter = lastHit.sort().stream()
                        .map(LogSearchService::fieldValueToPrimitive)
                        .toList();
            }
        }

        long totalHits = response.hits().total() != null ? response.hits().total().value() : 0;
        long tookMs = response.took();

        return new LogSearchResponse(entries, totalHits, hasMore, nextSearchAfter, tookMs);
    }

    @CircuitBreaker(name = "opensearch-search", fallbackMethod = "getByIdFallback")
    @Retry(name = "opensearch-search")
    public LogEntry getById(String id, String serviceId) throws Exception {
        String postgresTenantId = getPostgresTenantId();
        SearchTargetResolver.ResolvedSearchTarget target = searchTargetResolver.resolve(serviceId, postgresTenantId);
        String indexName = target.indexName();

        org.opensearch.client.opensearch.core.GetResponse<Map> response;
        try {
            response = openSearchClient.get(g -> g
                    .index(indexName)
                    .id(id), Map.class);
        } catch (Exception e) {
            if (isIndexNotFound(e)) {
                return null;
            }
            throw e;
        }

        if (!response.found() || response.source() == null) {
            return null;
        }

        Map<String, Object> source = response.source();
        String docTenantId = source.get("tenant_id") != null ? source.get("tenant_id").toString() : null;
        if (!postgresTenantId.equals(docTenantId)) {
            return null;
        }

        return mapSourceToLogEntry(id, source);
    }

    private LogSearchRequest applyDefaults(LogSearchRequest request) {
        Instant now = Instant.now();
        Instant from = request.from() != null ? request.from()
                : now.minusSeconds((long) searchProperties.defaultTimeRangeMinutes() * 60);
        Instant to = request.to() != null ? request.to() : now;
        int size = request.size() != null ? Math.min(request.size(), searchProperties.maxPageSize())
                : searchProperties.defaultPageSize();
        String sortField = request.sortField() != null ? request.sortField() : "@timestamp";
        String sortOrder = request.sortOrder() != null ? request.sortOrder() : "desc";

        return new LogSearchRequest(
                request.serviceId(), request.query(), from, to, request.level(),
                request.fieldFilters(), request.searchAfter(), size, sortField, sortOrder
        );
    }

    private LogEntry mapHitToLogEntry(Hit<Map> hit) {
        Map<String, Object> source = hit.source();
        if (source == null) {
            return new LogEntry(hit.id(), null, null, null, null, Map.of());
        }
        return mapSourceToLogEntry(hit.id(), source);
    }

    @SuppressWarnings("unchecked")
    private LogEntry mapSourceToLogEntry(String id, Map<String, Object> source) {
        Instant timestamp = source.get("@timestamp") != null
                ? Instant.parse(source.get("@timestamp").toString()) : null;
        String level = source.get("level") != null ? source.get("level").toString() : null;
        String message = source.get("message") != null ? source.get("message").toString() : null;
        String raw = source.get("raw") != null ? source.get("raw").toString() : null;

        Map<String, Object> fields = new LinkedHashMap<>(source);
        fields.remove("@timestamp");
        fields.remove("level");
        fields.remove("message");
        fields.remove("raw");
        fields.remove("tenant_id");

        return new LogEntry(id, timestamp, level, message, raw, fields);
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

    private static LogSearchResponse emptySearchResponse() {
        return new LogSearchResponse(List.of(), 0L, false, Collections.emptyList(), 0L);
    }

    private LogSearchResponse searchFallback(LogSearchRequest request, CallNotPermittedException e) {
        throw new ServiceUnavailableException("Search temporarily unavailable - OpenSearch circuit breaker is open");
    }

    private LogSearchResponse searchFallback(LogSearchRequest request, Exception e) {
        log.error("Search failed after all retries for service {}", request.serviceId(), e);
        throw new ServiceUnavailableException("Search backend unavailable");
    }

    private LogEntry getByIdFallback(String id, String serviceId, CallNotPermittedException e) {
        throw new ServiceUnavailableException("Search temporarily unavailable - OpenSearch circuit breaker is open");
    }

    private LogEntry getByIdFallback(String id, String serviceId, Exception e) {
        log.error("Get by ID failed for {} in service {}", id, serviceId, e);
        throw new ServiceUnavailableException("Search backend unavailable");
    }

    private static Object fieldValueToPrimitive(FieldValue fv) {
        if (fv.isString()) return fv.stringValue();
        if (fv.isLong()) return fv.longValue();
        if (fv.isDouble()) return fv.doubleValue();
        if (fv.isBoolean()) return fv.booleanValue();
        if (fv.isNull()) return null;
        return fv._toJsonString();
    }

    private static FieldValue objectToFieldValue(Object v) {
        if (v instanceof Number n) {
            if (v instanceof Double || v instanceof Float) return FieldValue.of(n.doubleValue());
            return FieldValue.of(n.longValue());
        }
        if (v instanceof Boolean b) return FieldValue.of(b);
        if (v instanceof String s) {
            // Try parsing as number first (JSON may deserialize longs as strings)
            try {
                return FieldValue.of(Long.parseLong(s));
            } catch (NumberFormatException ignored) {}
            return FieldValue.of(s);
        }
        return FieldValue.of(v.toString());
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
}

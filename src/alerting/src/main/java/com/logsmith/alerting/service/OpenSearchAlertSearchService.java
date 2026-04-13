package com.logsmith.alerting.service;

import lombok.extern.slf4j.Slf4j;
import org.opensearch.client.json.JsonData;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch.core.SearchResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Queries OpenSearch for event counts within a time window.
 * Index naming follows the Kafka Connect sink: {@code logs-{tenantId}--{serviceId}}
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "alert.engine.search.stub", havingValue = "false")
public class OpenSearchAlertSearchService implements AlertSearchService {

    private static final Pattern EXPLICIT_FIELD = Pattern.compile(
            "(?i)(?<![\\w])([a-zA-Z_][\\w.-]*)\\s*:");

    /**
     * Lucene {@code query_string} range syntax (e.g. {@code status:[400 TO 499]}) does not reliably
     * match numeric {@code long} fields in OpenSearch — use a native range query instead.
     */
    private static final Pattern NUMERIC_FIELD_RANGE = Pattern.compile(
            "^\\s*([a-zA-Z_][\\w.-]*)\\s*:\\s*\\[(\\d+)\\s+TO\\s+(\\d+)\\]\\s*$",
            Pattern.CASE_INSENSITIVE);

    private final OpenSearchClient client;

    public OpenSearchAlertSearchService(OpenSearchClient client) {
        this.client = client;
    }

    @Override
    public long countEventsForWindow(UUID tenantId, UUID serviceId, String query, Duration window) {
        if (tenantId == null) {
            log.warn("tenantId is null — returning 0");
            return 0L;
        }

        String index = indexName(tenantId, serviceId);
        Instant now = Instant.now();
        Instant from = now.minus(window);

        try {
            SearchResponse<Void> response = client.search(s -> s
                    .index(index)
                    .size(0)
                    .trackTotalHits(t -> t.enabled(true))
                    .query(q -> q.bool(b -> {
                        b.must(m -> m.range(r -> r.field("@timestamp")
                                .gte(JsonData.of(from.toString()))
                                .lte(JsonData.of(now.toString()))));

                        if (query == null || query.isBlank()) {
                            b.must(m -> m.matchAll(ma -> ma));
                        } else {
                            Optional<NumericFieldRange> numericRange = parseNumericFieldRange(query);
                            if (numericRange.isPresent()) {
                                NumericFieldRange nr = numericRange.get();
                                b.must(m -> m.range(r -> r.field(nr.field())
                                        .gte(JsonData.of(nr.min()))
                                        .lte(JsonData.of(nr.max()))));
                            } else {
                                b.must(m -> m.queryString(qs -> {
                                    qs.query(query).lenient(true);
                                    // default_field=message breaks field-qualified queries (e.g. status:[500 TO 599])
                                    if (!queryUsesExplicitField(query)) {
                                        qs.defaultField("message");
                                    }
                                    return qs;
                                }));
                            }
                        }
                        return b;
                    })),
                    Void.class
            );

            long total = response.hits().total().value();
            log.info("OpenSearch alert count: index={}, window=[{}, {}] ({}s), query='{}', total={}",
                    index, from, now, window.getSeconds(), query, total);
            return total;
        } catch (Exception e) {
            if (e.getMessage() != null && e.getMessage().contains("index_not_found_exception")) {
                log.debug("Index {} does not exist yet — returning count 0", index);
            } else {
                log.warn("OpenSearch query failed for index {}: {}", index, e.getMessage());
            }
            return 0L;
        }
    }

    record NumericFieldRange(String field, long min, long max) {
    }

    /**
     * Parses a single-clause query of the form {@code field:[min TO max]} for use with a native
     * {@code range} query on numeric fields (e.g. HTTP {@code status}).
     */
    static Optional<NumericFieldRange> parseNumericFieldRange(String query) {
        if (query == null || query.isBlank()) {
            return Optional.empty();
        }
        Matcher m = NUMERIC_FIELD_RANGE.matcher(query.trim());
        if (!m.matches()) {
            return Optional.empty();
        }
        String field = m.group(1);
        long min = Long.parseLong(m.group(2));
        long max = Long.parseLong(m.group(3));
        return Optional.of(new NumericFieldRange(field, min, max));
    }

    static boolean queryUsesExplicitField(String query) {
        if (query == null || query.isBlank()) {
            return false;
        }
        Matcher m = EXPLICIT_FIELD.matcher(query);
        while (m.find()) {
            String field = m.group(1);
            if (!"http".equalsIgnoreCase(field) && !"https".equalsIgnoreCase(field)) {
                return true;
            }
        }
        return false;
    }

    static String indexName(UUID tenantId, UUID serviceId) {
        if (serviceId != null) {
            return "logs-" + tenantId + "--" + serviceId;
        }
        return "logs-" + tenantId + "--*";
    }
}

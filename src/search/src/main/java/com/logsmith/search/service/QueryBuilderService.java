package com.logsmith.search.service;

import com.logsmith.search.dto.request.AggregationRequest;
import com.logsmith.search.dto.request.LogSearchRequest;
import org.opensearch.client.json.JsonData;
import org.opensearch.client.opensearch._types.FieldValue;
import org.opensearch.client.opensearch._types.query_dsl.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class QueryBuilderService {

    public Query buildSearchQuery(LogSearchRequest request, String tenantId) {
        return Query.of(q -> q.bool(b -> {
            b.filter(f -> f.term(t -> t
                    .field("tenant_id")
                    .value(FieldValue.of(tenantId))
            ));

            b.filter(f -> f.range(r -> r
                    .field("@timestamp")
                    .gte(JsonData.of(request.from().toString()))
                    .lte(JsonData.of(request.to().toString()))
            ));

            if (request.query() != null && !request.query().isBlank()) {
                b.must(m -> m.queryString(qs -> qs
                        .query(request.query())
                        .defaultField("message")
                        .lenient(true)
                ));
            }

            if (request.level() != null && !request.level().isBlank()) {
                b.filter(f -> f.term(t -> t
                        .field("level")
                        .value(FieldValue.of(request.level()))
                ));
            }

            if (request.fieldFilters() != null) {
                request.fieldFilters().forEach((field, value) ->
                        b.filter(f -> f.term(t -> t
                                .field(field)
                                .value(FieldValue.of(value))
                        ))
                );
            }

            return b;
        }));
    }

    public Query buildAggregationQuery(AggregationRequest request, String tenantId, Instant from, Instant to) {
        return Query.of(q -> q.bool(b -> {
            b.filter(f -> f.term(t -> t
                    .field("tenant_id")
                    .value(FieldValue.of(tenantId))
            ));

            b.filter(f -> f.range(r -> r
                    .field("@timestamp")
                    .gte(JsonData.of(from.toString()))
                    .lte(JsonData.of(to.toString()))
            ));

            if (request.query() != null && !request.query().isBlank()) {
                b.must(m -> m.queryString(qs -> qs
                        .query(request.query())
                        .defaultField("message")
                        .lenient(true)
                ));
            }

            if (request.level() != null && !request.level().isBlank()) {
                b.filter(f -> f.term(t -> t
                        .field("level")
                        .value(FieldValue.of(request.level()))
                ));
            }

            if (request.fieldFilters() != null) {
                request.fieldFilters().forEach((field, value) ->
                        b.filter(f -> f.term(t -> t
                                .field(field)
                                .value(FieldValue.of(value))
                        ))
                );
            }

            return b;
        }));
    }

    public String buildIndexName(String tenantId, String serviceId) {
        return "logs-" + tenantId + "--" + serviceId;
    }
}

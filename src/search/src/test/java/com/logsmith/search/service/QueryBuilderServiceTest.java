package com.logsmith.search.service;

import com.logsmith.search.dto.request.AggregationRequest;
import com.logsmith.search.dto.request.LogSearchRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.opensearch.client.opensearch._types.query_dsl.BoolQuery;
import org.opensearch.client.opensearch._types.query_dsl.Query;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("QueryBuilderService Tests")
class QueryBuilderServiceTest {

    private final QueryBuilderService queryBuilderService = new QueryBuilderService();

    private static final UUID SERVICE_ID = UUID.randomUUID();
    private static final String TENANT_ID = "tenant-123";
    private static final Instant FROM = Instant.parse("2026-03-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2026-03-01T23:59:59Z");

    @Nested
    @DisplayName("buildSearchQuery()")
    class BuildSearchQueryTests {

        @Test
        @DisplayName("should always include tenant_id filter")
        void shouldIncludeTenantIdFilter() {
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, null, FROM, TO, null, null, null, null, null, null);

            Query query = queryBuilderService.buildSearchQuery(request, TENANT_ID);

            BoolQuery boolQuery = query.bool();
            assertThat(boolQuery).isNotNull();
            assertThat(boolQuery.filter()).isNotEmpty();

            boolean hasTenantFilter = boolQuery.filter().stream()
                    .anyMatch(f -> f.isTerm()
                            && "tenant_id".equals(f.term().field())
                            && TENANT_ID.equals(f.term().value().stringValue()));
            assertThat(hasTenantFilter).isTrue();
        }

        @Test
        @DisplayName("should include time range filter")
        void shouldIncludeTimeRangeFilter() {
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, null, FROM, TO, null, null, null, null, null, null);

            Query query = queryBuilderService.buildSearchQuery(request, TENANT_ID);

            BoolQuery boolQuery = query.bool();
            boolean hasTimeRange = boolQuery.filter().stream()
                    .anyMatch(f -> f.isRange() && "@timestamp".equals(f.range().field()));
            assertThat(hasTimeRange).isTrue();
        }

        @Test
        @DisplayName("should add Lucene query_string when query is provided")
        void shouldAddQueryString() {
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, "error AND timeout", FROM, TO, null, null, null, null, null, null);

            Query query = queryBuilderService.buildSearchQuery(request, TENANT_ID);

            BoolQuery boolQuery = query.bool();
            assertThat(boolQuery.must()).hasSize(1);
            assertThat(boolQuery.must().getFirst().isQueryString()).isTrue();
            assertThat(boolQuery.must().getFirst().queryString().query()).isEqualTo("error AND timeout");
        }

        @Test
        @DisplayName("should not add query_string when query is null")
        void shouldNotAddQueryStringWhenNull() {
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, null, FROM, TO, null, null, null, null, null, null);

            Query query = queryBuilderService.buildSearchQuery(request, TENANT_ID);

            assertThat(query.bool().must()).isEmpty();
        }

        @Test
        @DisplayName("should not add query_string when query is blank")
        void shouldNotAddQueryStringWhenBlank() {
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, "   ", FROM, TO, null, null, null, null, null, null);

            Query query = queryBuilderService.buildSearchQuery(request, TENANT_ID);

            assertThat(query.bool().must()).isEmpty();
        }

        @Test
        @DisplayName("should add level filter when provided")
        void shouldAddLevelFilter() {
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, null, FROM, TO, "ERROR", null, null, null, null, null);

            Query query = queryBuilderService.buildSearchQuery(request, TENANT_ID);

            boolean hasLevelFilter = query.bool().filter().stream()
                    .anyMatch(f -> f.isTerm()
                            && "level".equals(f.term().field())
                            && "ERROR".equals(f.term().value().stringValue()));
            assertThat(hasLevelFilter).isTrue();
        }

        @Test
        @DisplayName("should not add level filter when null")
        void shouldNotAddLevelFilterWhenNull() {
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, null, FROM, TO, null, null, null, null, null, null);

            Query query = queryBuilderService.buildSearchQuery(request, TENANT_ID);

            boolean hasLevelFilter = query.bool().filter().stream()
                    .anyMatch(f -> f.isTerm() && "level".equals(f.term().field()));
            assertThat(hasLevelFilter).isFalse();
        }

        @Test
        @DisplayName("should add field filters")
        void shouldAddFieldFilters() {
            Map<String, String> filters = Map.of("host", "server-1", "status_code", "500");
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, null, FROM, TO, null, filters, null, null, null, null);

            Query query = queryBuilderService.buildSearchQuery(request, TENANT_ID);

            boolean hasHostFilter = query.bool().filter().stream()
                    .anyMatch(f -> f.isTerm()
                            && "host".equals(f.term().field())
                            && "server-1".equals(f.term().value().stringValue()));
            boolean hasStatusFilter = query.bool().filter().stream()
                    .anyMatch(f -> f.isTerm()
                            && "status_code".equals(f.term().field())
                            && "500".equals(f.term().value().stringValue()));
            assertThat(hasHostFilter).isTrue();
            assertThat(hasStatusFilter).isTrue();
        }

        @Test
        @DisplayName("should combine all filters in a single bool query")
        void shouldCombineAllFilters() {
            Map<String, String> filters = Map.of("host", "server-1");
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, "error", FROM, TO, "ERROR", filters, null, null, null, null);

            Query query = queryBuilderService.buildSearchQuery(request, TENANT_ID);

            BoolQuery boolQuery = query.bool();
            // tenant_id + timestamp + level + host = 4 filters
            assertThat(boolQuery.filter()).hasSize(4);
            // query_string = 1 must
            assertThat(boolQuery.must()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("buildAggregationQuery()")
    class BuildAggregationQueryTests {

        @Test
        @DisplayName("should build query with tenant_id and time range")
        void shouldBuildBasicAggregationQuery() {
            AggregationRequest request = new AggregationRequest(
                    SERVICE_ID, null, FROM, TO, null, null);

            Query query = queryBuilderService.buildAggregationQuery(request, TENANT_ID, FROM, TO);

            BoolQuery boolQuery = query.bool();
            assertThat(boolQuery.filter()).hasSize(2); // tenant_id + time range
            assertThat(boolQuery.must()).isEmpty();
        }

        @Test
        @DisplayName("should include optional query and level filter")
        void shouldIncludeOptionalFilters() {
            AggregationRequest request = new AggregationRequest(
                    SERVICE_ID, "timeout", FROM, TO, "WARN", null);

            Query query = queryBuilderService.buildAggregationQuery(request, TENANT_ID, FROM, TO);

            BoolQuery boolQuery = query.bool();
            // tenant_id + time range + level = 3 filters
            assertThat(boolQuery.filter()).hasSize(3);
            assertThat(boolQuery.must()).hasSize(1);
        }
    }

    @Nested
    @DisplayName("buildIndexName()")
    class BuildIndexNameTests {

        @Test
        @DisplayName("should build correct index name pattern")
        void shouldBuildCorrectIndexName() {
            String result = queryBuilderService.buildIndexName("tenant-abc", "service-123");
            assertThat(result).isEqualTo("logs-tenant-abc--service-123");
        }
    }
}

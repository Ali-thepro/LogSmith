package com.logsmith.search.service;

import com.logsmith.search.config.SearchProperties;
import com.logsmith.search.dto.request.AggregationRequest;
import com.logsmith.search.dto.response.*;
import com.logsmith.search.util.RequestContextTestUtils;
import com.logsmith.shared.security.TenantContext;
import com.logsmith.shared.security.TenantContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch._types.aggregations.*;
import org.opensearch.client.opensearch._types.query_dsl.Query;
import org.opensearch.client.opensearch.core.SearchResponse;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AggregationService Tests")
class AggregationServiceTest {

    @Mock
    private OpenSearchClient openSearchClient;

    @Mock
    private QueryBuilderService queryBuilderService;

    @Mock
    private SearchTargetResolver searchTargetResolver;

    @InjectMocks
    private AggregationService aggregationService;

    private static final String TENANT_ID = "tenant-123";
    private static final String SERVICE_ID = "service-123";
    private static final Instant FROM = Instant.parse("2026-03-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2026-03-01T23:59:59Z");
    private static final SearchProperties SEARCH_PROPERTIES = new SearchProperties(100, 500, 15, 30);

    @BeforeEach
    void setUp() throws Exception {
        var field = AggregationService.class.getDeclaredField("searchProperties");
        field.setAccessible(true);
        field.set(aggregationService, SEARCH_PROPERTIES);

        TenantContextHolder.setContext(new TenantContext(
                TENANT_ID, "test-alias", "user-1", "user@test.com",
                List.of(), List.of(), Set.of()
        ));

        // Mock HTTP request context with PostgreSQL tenant ID header
        RequestContextTestUtils.setPostgresTenantIdHeader(TENANT_ID);

        lenient().when(queryBuilderService.buildIndexName(anyString(), anyString()))
                .thenReturn("logs-" + TENANT_ID + "--" + SERVICE_ID);
        lenient().when(searchTargetResolver.resolve(anyString(), anyString()))
                .thenReturn(new SearchTargetResolver.ResolvedSearchTarget(
                        SERVICE_ID,
                        "logs-" + TENANT_ID + "--" + SERVICE_ID,
                        false
                ));
        lenient().when(queryBuilderService.buildAggregationQuery(any(), anyString(), any(), any()))
                .thenReturn(Query.of(q -> q.matchAll(m -> m)));
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
        RequestContextTestUtils.clearRequestContext();
    }

    @Nested
    @DisplayName("histogram()")
    class HistogramTests {

        @Test
        @DisplayName("should return histogram buckets")
        @SuppressWarnings("unchecked")
        void shouldReturnHistogramBuckets() throws Exception {
            DateHistogramBucket bucket1 = mock(DateHistogramBucket.class);
            when(bucket1.key()).thenReturn(1709251200000L);
            when(bucket1.docCount()).thenReturn(42L);

            DateHistogramBucket bucket2 = mock(DateHistogramBucket.class);
            when(bucket2.key()).thenReturn(1709254800000L);
            when(bucket2.docCount()).thenReturn(18L);

            DateHistogramAggregate histAgg = mock(DateHistogramAggregate.class);
            Buckets<DateHistogramBucket> buckets = mock(Buckets.class);
            when(buckets.array()).thenReturn(List.of(bucket1, bucket2));
            when(histAgg.buckets()).thenReturn(buckets);

            Aggregate aggregate = mock(Aggregate.class);
            when(aggregate.dateHistogram()).thenReturn(histAgg);

            SearchResponse<Void> response = mock(SearchResponse.class);
            when(response.aggregations()).thenReturn(Map.of("log_histogram", aggregate));

            when(openSearchClient.search(any(java.util.function.Function.class), eq(Void.class)))
                    .thenReturn(response);

            AggregationRequest request = new AggregationRequest(SERVICE_ID, null, FROM, TO, null, null);
            HistogramResponse result = aggregationService.histogram(request, "5m");

            assertThat(result.buckets()).hasSize(2);
            assertThat(result.totalCount()).isEqualTo(60);
            assertThat(result.buckets().get(0).count()).isEqualTo(42);
        }

        @Test
        @DisplayName("should return empty histogram for no data")
        @SuppressWarnings("unchecked")
        void shouldReturnEmptyHistogram() throws Exception {
            DateHistogramAggregate histAgg = mock(DateHistogramAggregate.class);
            Buckets<DateHistogramBucket> buckets = mock(Buckets.class);
            when(buckets.array()).thenReturn(Collections.emptyList());
            when(histAgg.buckets()).thenReturn(buckets);

            Aggregate aggregate = mock(Aggregate.class);
            when(aggregate.dateHistogram()).thenReturn(histAgg);

            SearchResponse<Void> response = mock(SearchResponse.class);
            when(response.aggregations()).thenReturn(Map.of("log_histogram", aggregate));

            when(openSearchClient.search(any(java.util.function.Function.class), eq(Void.class)))
                    .thenReturn(response);

            AggregationRequest request = new AggregationRequest(SERVICE_ID, null, FROM, TO, null, null);
            HistogramResponse result = aggregationService.histogram(request, "1h");

            assertThat(result.buckets()).isEmpty();
            assertThat(result.totalCount()).isZero();
        }
    }

    @Nested
    @DisplayName("levelDistribution()")
    class LevelDistributionTests {

        @Test
        @DisplayName("should return level counts")
        @SuppressWarnings("unchecked")
        void shouldReturnLevelCounts() throws Exception {
            StringTermsBucket errorBucket = mock(StringTermsBucket.class);
            when(errorBucket.key()).thenReturn("ERROR");
            when(errorBucket.docCount()).thenReturn(100L);

            StringTermsBucket warnBucket = mock(StringTermsBucket.class);
            when(warnBucket.key()).thenReturn("WARN");
            when(warnBucket.docCount()).thenReturn(50L);

            StringTermsAggregate termsAgg = mock(StringTermsAggregate.class);
            Buckets<StringTermsBucket> buckets = mock(Buckets.class);
            when(buckets.array()).thenReturn(List.of(errorBucket, warnBucket));
            when(termsAgg.buckets()).thenReturn(buckets);

            Aggregate aggregate = mock(Aggregate.class);
            when(aggregate.isSterms()).thenReturn(true);
            when(aggregate.sterms()).thenReturn(termsAgg);

            SearchResponse<Void> response = mock(SearchResponse.class);
            when(response.aggregations()).thenReturn(Map.of("level_dist", aggregate));

            when(openSearchClient.search(any(java.util.function.Function.class), eq(Void.class)))
                    .thenReturn(response);

            AggregationRequest request = new AggregationRequest(SERVICE_ID, null, FROM, TO, null, null);
            LevelDistributionResponse result = aggregationService.levelDistribution(request);

            assertThat(result.levels()).hasSize(2);
            assertThat(result.levels().get("ERROR")).isEqualTo(100);
            assertThat(result.levels().get("WARN")).isEqualTo(50);
            assertThat(result.totalCount()).isEqualTo(150);
        }
    }

    @Nested
    @DisplayName("topValues()")
    class TopValuesTests {

        @Test
        @DisplayName("should return top field values")
        @SuppressWarnings("unchecked")
        void shouldReturnTopValues() throws Exception {
            StringTermsBucket bucket = mock(StringTermsBucket.class);
            when(bucket.key()).thenReturn("server-1");
            when(bucket.docCount()).thenReturn(200L);

            StringTermsAggregate termsAgg = mock(StringTermsAggregate.class);
            Buckets<StringTermsBucket> buckets = mock(Buckets.class);
            when(buckets.array()).thenReturn(List.of(bucket));
            when(termsAgg.buckets()).thenReturn(buckets);

            Aggregate aggregate = mock(Aggregate.class);
            when(aggregate.isSterms()).thenReturn(true);
            when(aggregate.sterms()).thenReturn(termsAgg);

            SearchResponse<Void> response = mock(SearchResponse.class);
            when(response.aggregations()).thenReturn(Map.of("top_values", aggregate));

            when(openSearchClient.search(any(java.util.function.Function.class), eq(Void.class)))
                    .thenReturn(response);

            AggregationRequest request = new AggregationRequest(SERVICE_ID, null, FROM, TO, null, null);
            TopValuesResponse result = aggregationService.topValues(request, "host", 10);

            assertThat(result.field()).isEqualTo("host");
            assertThat(result.values()).hasSize(1);
            assertThat(result.values().getFirst().value()).isEqualTo("server-1");
            assertThat(result.values().getFirst().count()).isEqualTo(200);
        }
    }

    @Nested
    @DisplayName("cardinality()")
    class CardinalityTests {

        @Test
        @DisplayName("should return unique count for field")
        @SuppressWarnings("unchecked")
        void shouldReturnUniqueCount() throws Exception {
            CardinalityAggregate cardAgg = mock(CardinalityAggregate.class);
            when(cardAgg.value()).thenReturn(42L);

            Aggregate aggregate = mock(Aggregate.class);
            when(aggregate.cardinality()).thenReturn(cardAgg);

            SearchResponse<Void> response = mock(SearchResponse.class);
            when(response.aggregations()).thenReturn(Map.of("cardinality", aggregate));

            when(openSearchClient.search(any(java.util.function.Function.class), eq(Void.class)))
                    .thenReturn(response);

            AggregationRequest request = new AggregationRequest(SERVICE_ID, null, FROM, TO, null, null);
            CardinalityResponse result = aggregationService.cardinality(request, "host");

            assertThat(result.field()).isEqualTo("host");
            assertThat(result.uniqueCount()).isEqualTo(42);
        }
    }

    @Nested
    @DisplayName("stats()")
    class StatsTests {

        @Test
        @DisplayName("should return stats for numeric field")
        @SuppressWarnings("unchecked")
        void shouldReturnStats() throws Exception {
            StatsAggregate statsAgg = mock(StatsAggregate.class);
            when(statsAgg.min()).thenReturn(10.0);
            when(statsAgg.max()).thenReturn(500.0);
            when(statsAgg.avg()).thenReturn(120.5);
            when(statsAgg.sum()).thenReturn(12050.0);
            when(statsAgg.count()).thenReturn(100L);

            Aggregate aggregate = mock(Aggregate.class);
            when(aggregate.stats()).thenReturn(statsAgg);

            SearchResponse<Void> response = mock(SearchResponse.class);
            when(response.aggregations()).thenReturn(Map.of("stats", aggregate));

            when(openSearchClient.search(any(java.util.function.Function.class), eq(Void.class)))
                    .thenReturn(response);

            AggregationRequest request = new AggregationRequest(SERVICE_ID, null, FROM, TO, null, null);
            StatsResponse result = aggregationService.stats(request, "response_time");

            assertThat(result.field()).isEqualTo("response_time");
            assertThat(result.min()).isEqualTo(10.0);
            assertThat(result.max()).isEqualTo(500.0);
            assertThat(result.avg()).isEqualTo(120.5);
            assertThat(result.sum()).isEqualTo(12050.0);
            assertThat(result.count()).isEqualTo(100);
        }
    }

    @Nested
    @DisplayName("multiTerm()")
    class MultiTermTests {

        @Test
        @DisplayName("should return nested group-by results")
        @SuppressWarnings("unchecked")
        void shouldReturnMultiTermResults() throws Exception {
            StringTermsBucket innerBucket = mock(StringTermsBucket.class);
            when(innerBucket.key()).thenReturn("500");
            when(innerBucket.docCount()).thenReturn(30L);

            StringTermsAggregate innerAgg = mock(StringTermsAggregate.class);
            Buckets<StringTermsBucket> innerBuckets = mock(Buckets.class);
            when(innerBuckets.array()).thenReturn(List.of(innerBucket));
            when(innerAgg.buckets()).thenReturn(innerBuckets);

            Aggregate innerAggregate = mock(Aggregate.class);
            when(innerAggregate.isSterms()).thenReturn(true);
            when(innerAggregate.sterms()).thenReturn(innerAgg);

            StringTermsBucket outerBucket = mock(StringTermsBucket.class);
            when(outerBucket.key()).thenReturn("ERROR");
            lenient().when(outerBucket.docCount()).thenReturn(100L);
            when(outerBucket.aggregations()).thenReturn(Map.of("inner", innerAggregate));

            StringTermsAggregate outerAgg = mock(StringTermsAggregate.class);
            Buckets<StringTermsBucket> outerBuckets = mock(Buckets.class);
            when(outerBuckets.array()).thenReturn(List.of(outerBucket));
            when(outerAgg.buckets()).thenReturn(outerBuckets);

            Aggregate outerAggregate = mock(Aggregate.class);
            when(outerAggregate.isSterms()).thenReturn(true);
            when(outerAggregate.sterms()).thenReturn(outerAgg);

            SearchResponse<Void> response = mock(SearchResponse.class);
            when(response.aggregations()).thenReturn(Map.of("outer", outerAggregate));

            when(openSearchClient.search(any(java.util.function.Function.class), eq(Void.class)))
                    .thenReturn(response);

            AggregationRequest request = new AggregationRequest(SERVICE_ID, null, FROM, TO, null, null);
            MultiTermResponse result = aggregationService.multiTerm(request, "level", "status_code");

            assertThat(result.groupBy()).isEqualTo("level");
            assertThat(result.subGroupBy()).isEqualTo("status_code");
            assertThat(result.buckets()).hasSize(1);
            assertThat(result.buckets().getFirst().key()).isEqualTo("ERROR");
            assertThat(result.buckets().getFirst().subKey()).isEqualTo("500");
            assertThat(result.buckets().getFirst().count()).isEqualTo(30);
        }
    }

    @Nested
    @DisplayName("Time range defaults")
    class TimeRangeDefaultTests {

        @Test
        @DisplayName("should apply default time range when not provided")
        @SuppressWarnings("unchecked")
        void shouldApplyDefaultTimeRange() throws Exception {
            DateHistogramAggregate histAgg = mock(DateHistogramAggregate.class);
            Buckets<DateHistogramBucket> buckets = mock(Buckets.class);
            when(buckets.array()).thenReturn(Collections.emptyList());
            when(histAgg.buckets()).thenReturn(buckets);

            Aggregate aggregate = mock(Aggregate.class);
            when(aggregate.dateHistogram()).thenReturn(histAgg);

            SearchResponse<Void> response = mock(SearchResponse.class);
            when(response.aggregations()).thenReturn(Map.of("log_histogram", aggregate));

            when(openSearchClient.search(any(java.util.function.Function.class), eq(Void.class)))
                    .thenReturn(response);

            AggregationRequest request = new AggregationRequest(SERVICE_ID, null, null, null, null, null);
            aggregationService.histogram(request, "5m");

            verify(queryBuilderService).buildAggregationQuery(eq(request), eq(TENANT_ID),
                    argThat(from -> from != null),
                    argThat(to -> to != null));
        }
    }
}

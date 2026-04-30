package com.logsmith.search.service;

import com.logsmith.search.config.SearchProperties;
import com.logsmith.search.dto.request.LogSearchRequest;
import com.logsmith.search.dto.response.LogEntry;
import com.logsmith.search.dto.response.LogSearchResponse;
import com.logsmith.search.metrics.SearchMetrics;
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
import org.opensearch.client.opensearch._types.ShardStatistics;
import org.opensearch.client.opensearch._types.query_dsl.Query;
import org.opensearch.client.opensearch.core.GetResponse;
import org.opensearch.client.opensearch.core.SearchResponse;
import org.opensearch.client.opensearch.core.search.HitsMetadata;
import org.opensearch.client.opensearch.core.search.Hit;
import org.opensearch.client.opensearch.core.search.TotalHits;
import org.opensearch.client.opensearch.core.search.TotalHitsRelation;

import org.opensearch.client.opensearch._types.FieldValue;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("LogSearchService Tests")
class LogSearchServiceTest {

    @Mock
    private OpenSearchClient openSearchClient;

    @Mock
    private QueryBuilderService queryBuilderService;

    @Mock
    private SearchTargetResolver searchTargetResolver;

    @Mock
    private SearchMetrics searchMetrics;

    @InjectMocks
    private LogSearchService logSearchService;

    private static final String TENANT_ID = "tenant-123";
    private static final String SERVICE_ID = "service-123";
    private static final SearchProperties SEARCH_PROPERTIES = new SearchProperties(100, 500, 15, 30);

    @BeforeEach
    void setUp() throws Exception {
        // Inject searchProperties via reflection since it's final
        var field = LogSearchService.class.getDeclaredField("searchProperties");
        field.setAccessible(true);
        field.set(logSearchService, SEARCH_PROPERTIES);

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
        lenient().when(queryBuilderService.buildSearchQuery(any(), anyString()))
                .thenReturn(Query.of(q -> q.matchAll(m -> m)));
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
        RequestContextTestUtils.clearRequestContext();
    }

    @Nested
    @DisplayName("search()")
    class SearchTests {

        @Test
        @DisplayName("should apply default time range when not provided")
        void shouldApplyDefaultTimeRange() throws Exception {
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, null, null, null, null, null, null, null, null, null);

            mockEmptySearchResponse();

            logSearchService.search(request);

            verify(queryBuilderService).buildSearchQuery(argThat(resolved ->
                    resolved.from() != null && resolved.to() != null
            ), eq(TENANT_ID));
        }

        @Test
        @DisplayName("should cap page size at max")
        void shouldCapPageSize() throws Exception {
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, null, Instant.now().minusSeconds(60), Instant.now(),
                    null, null, null, 999, null, null);

            mockEmptySearchResponse();

            logSearchService.search(request);

            verify(queryBuilderService).buildSearchQuery(argThat(resolved ->
                    resolved.size() == 500
            ), eq(TENANT_ID));
        }

        @Test
        @DisplayName("should use default page size when not provided")
        void shouldUseDefaultPageSize() throws Exception {
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, null, Instant.now().minusSeconds(60), Instant.now(),
                    null, null, null, null, null, null);

            mockEmptySearchResponse();

            logSearchService.search(request);

            verify(queryBuilderService).buildSearchQuery(argThat(resolved ->
                    resolved.size() == 100
            ), eq(TENANT_ID));
        }

        @Test
        @DisplayName("should default sort to @timestamp desc")
        void shouldDefaultSortToTimestampDesc() throws Exception {
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, null, Instant.now().minusSeconds(60), Instant.now(),
                    null, null, null, null, null, null);

            mockEmptySearchResponse();

            logSearchService.search(request);

            verify(queryBuilderService).buildSearchQuery(argThat(resolved ->
                    "@timestamp".equals(resolved.sortField()) && "desc".equals(resolved.sortOrder())
            ), eq(TENANT_ID));
        }

        @Test
        @DisplayName("should return empty response for no hits")
        void shouldReturnEmptyResponse() throws Exception {
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, null, Instant.now().minusSeconds(60), Instant.now(),
                    null, null, null, null, null, null);

            mockEmptySearchResponse();

            LogSearchResponse response = logSearchService.search(request);

            assertThat(response.hits()).isEmpty();
            assertThat(response.totalHits()).isZero();
            assertThat(response.hasMore()).isFalse();
            assertThat(response.searchAfter()).isEmpty();
        }

        @Test
        @DisplayName("should detect hasMore when extra result exists")
        void shouldDetectHasMore() throws Exception {
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, null, Instant.now().minusSeconds(60), Instant.now(),
                    null, null, null, 2, null, null);

            // Return 3 hits (size+1=3) to indicate hasMore
            mockSearchResponseWithHits(3, 10);

            LogSearchResponse response = logSearchService.search(request);

            assertThat(response.hits()).hasSize(2); // returns only 'size' results
            assertThat(response.hasMore()).isTrue();
        }

        @Test
        @DisplayName("should set hasMore to false when exact results returned")
        void shouldSetHasMoreFalse() throws Exception {
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, null, Instant.now().minusSeconds(60), Instant.now(),
                    null, null, null, 5, null, null);

            // Return exactly 5 hits (less than size+1=6)
            mockSearchResponseWithHits(5, 5);

            LogSearchResponse response = logSearchService.search(request);

            assertThat(response.hits()).hasSize(5);
            assertThat(response.hasMore()).isFalse();
        }

        @Test
        @DisplayName("should map hit source fields correctly")
        void shouldMapHitFields() throws Exception {
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, null, Instant.now().minusSeconds(60), Instant.now(),
                    null, null, null, 10, null, null);

            Map<String, Object> source = Map.of(
                    "@timestamp", "2026-03-01T10:00:00Z",
                    "level", "ERROR",
                    "message", "Something failed",
                    "raw", "raw log line",
                    "tenant_id", TENANT_ID,
                    "host", "server-1"
            );
            mockSearchResponseWithSource(source);

            LogSearchResponse response = logSearchService.search(request);

            assertThat(response.hits()).hasSize(1);
            LogEntry entry = response.hits().getFirst();
            assertThat(entry.timestamp()).isEqualTo(Instant.parse("2026-03-01T10:00:00Z"));
            assertThat(entry.level()).isEqualTo("ERROR");
            assertThat(entry.message()).isEqualTo("Something failed");
            assertThat(entry.raw()).isEqualTo("raw log line");
            assertThat(entry.fields()).containsKey("host");
            assertThat(entry.fields()).doesNotContainKey("tenant_id");
            assertThat(entry.fields()).doesNotContainKey("@timestamp");
        }

        @Test
        @DisplayName("should use correct index name with tenant isolation")
        void shouldUseTenantIsolatedIndex() throws Exception {
            LogSearchRequest request = new LogSearchRequest(
                    SERVICE_ID, null, Instant.now().minusSeconds(60), Instant.now(),
                    null, null, null, null, null, null);

            mockEmptySearchResponse();

            logSearchService.search(request);

            verify(searchTargetResolver).resolve(SERVICE_ID, TENANT_ID);
        }
    }

    @Nested
    @DisplayName("getById()")
    class GetByIdTests {

        @Test
        @DisplayName("should return null when document not found")
        void shouldReturnNullWhenNotFound() throws Exception {
            GetResponse<Map> response = mock(GetResponse.class);
            when(response.found()).thenReturn(false);
            when(openSearchClient.get(any(java.util.function.Function.class), eq(Map.class)))
                    .thenReturn(response);

            LogEntry result = logSearchService.getById("doc-1", SERVICE_ID);

            assertThat(result).isNull();
        }

        @Test
        @DisplayName("should return null when tenant_id does not match")
        void shouldReturnNullForWrongTenant() throws Exception {
            Map<String, Object> source = Map.of(
                    "@timestamp", "2026-03-01T10:00:00Z",
                    "tenant_id", "other-tenant"
            );

            GetResponse<Map> response = mock(GetResponse.class);
            when(response.found()).thenReturn(true);
            when(response.source()).thenReturn(source);
            when(openSearchClient.get(any(java.util.function.Function.class), eq(Map.class)))
                    .thenReturn(response);

            LogEntry result = logSearchService.getById("doc-1", SERVICE_ID);

            assertThat(result).isNull();
        }

        @Test
        @DisplayName("should return log entry when found and tenant matches")
        void shouldReturnEntryWhenValid() throws Exception {
            Map<String, Object> source = Map.of(
                    "@timestamp", "2026-03-01T10:00:00Z",
                    "level", "INFO",
                    "message", "Test log",
                    "tenant_id", TENANT_ID
            );

            GetResponse<Map> response = mock(GetResponse.class);
            when(response.found()).thenReturn(true);
            when(response.source()).thenReturn(source);
            when(openSearchClient.get(any(java.util.function.Function.class), eq(Map.class)))
                    .thenReturn(response);

            LogEntry result = logSearchService.getById("doc-1", SERVICE_ID);

            assertThat(result).isNotNull();
            assertThat(result.id()).isEqualTo("doc-1");
            assertThat(result.level()).isEqualTo("INFO");
            assertThat(result.message()).isEqualTo("Test log");
        }
    }

    @SuppressWarnings("unchecked")
    private void mockEmptySearchResponse() throws Exception {
        SearchResponse<Map> response = mock(SearchResponse.class);
        HitsMetadata<Map> hitsMetadata = mock(HitsMetadata.class);
        TotalHits totalHits = mock(TotalHits.class);

        when(totalHits.value()).thenReturn(0L);
        when(hitsMetadata.hits()).thenReturn(Collections.emptyList());
        when(hitsMetadata.total()).thenReturn(totalHits);
        when(response.hits()).thenReturn(hitsMetadata);
        when(response.took()).thenReturn(5L);
        when(response.timedOut()).thenReturn(false);

        when(openSearchClient.search(any(java.util.function.Function.class), eq(Map.class)))
                .thenReturn(response);
    }

    @SuppressWarnings("unchecked")
    private void mockSearchResponseWithHits(int hitCount, long totalCount) throws Exception {
        SearchResponse<Map> response = mock(SearchResponse.class);
        HitsMetadata<Map> hitsMetadata = mock(HitsMetadata.class);
        TotalHits totalHits = mock(TotalHits.class);

        List<Hit<Map>> hits = new java.util.ArrayList<>();
        for (int i = 0; i < hitCount; i++) {
            Hit<Map> hit = mock(Hit.class);
            lenient().when(hit.id()).thenReturn("doc-" + i);
            lenient().when(hit.source()).thenReturn(Map.of(
                    "@timestamp", "2026-03-01T10:00:0" + i + "Z",
                    "level", "INFO",
                    "message", "Log " + i,
                    "tenant_id", TENANT_ID
            ));
            lenient().when(hit.sort()).thenReturn(List.of(FieldValue.of("sort-" + i)));
            hits.add(hit);
        }

        when(totalHits.value()).thenReturn(totalCount);
        when(hitsMetadata.hits()).thenReturn(hits);
        when(hitsMetadata.total()).thenReturn(totalHits);
        when(response.hits()).thenReturn(hitsMetadata);
        when(response.took()).thenReturn(10L);
        when(response.timedOut()).thenReturn(false);

        when(openSearchClient.search(any(java.util.function.Function.class), eq(Map.class)))
                .thenReturn(response);
    }

    @SuppressWarnings("unchecked")
    private void mockSearchResponseWithSource(Map<String, Object> source) throws Exception {
        SearchResponse<Map> response = mock(SearchResponse.class);
        HitsMetadata<Map> hitsMetadata = mock(HitsMetadata.class);
        TotalHits totalHits = mock(TotalHits.class);

        Hit<Map> hit = mock(Hit.class);
        when(hit.id()).thenReturn("doc-1");
        when(hit.source()).thenReturn(source);
        when(hit.sort()).thenReturn(List.of(FieldValue.of("sort-val")));

        when(totalHits.value()).thenReturn(1L);
        when(hitsMetadata.hits()).thenReturn(List.of(hit));
        when(hitsMetadata.total()).thenReturn(totalHits);
        when(response.hits()).thenReturn(hitsMetadata);
        when(response.took()).thenReturn(5L);
        when(response.timedOut()).thenReturn(false);

        when(openSearchClient.search(any(java.util.function.Function.class), eq(Map.class)))
                .thenReturn(response);
    }
}

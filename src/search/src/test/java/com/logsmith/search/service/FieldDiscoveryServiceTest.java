package com.logsmith.search.service;

import com.logsmith.search.dto.response.FieldInfo;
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
import org.opensearch.client.opensearch._types.mapping.*;
import org.opensearch.client.opensearch.indices.GetMappingResponse;
import org.opensearch.client.opensearch.indices.OpenSearchIndicesClient;
import org.opensearch.client.opensearch.indices.get_mapping.IndexMappingRecord;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FieldDiscoveryService Tests")
class FieldDiscoveryServiceTest {

    @Mock
    private OpenSearchClient openSearchClient;

    @Mock
    private QueryBuilderService queryBuilderService;

    @Mock
    private SearchTargetResolver searchTargetResolver;

    @InjectMocks
    private FieldDiscoveryService fieldDiscoveryService;

    private static final String TENANT_ID = "tenant-123";
    private static final String SERVICE_ID = "service-123";

    @BeforeEach
    void setUp() {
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
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
        RequestContextTestUtils.clearRequestContext();
    }

    @Nested
    @DisplayName("getFields()")
    class GetFieldsTests {

        @Test
        @DisplayName("should extract fields from index mapping")
        void shouldExtractFields() throws Exception {
            Map<String, Property> properties = new LinkedHashMap<>();
            properties.put("@timestamp", Property.of(p -> p.date(d -> d)));
            properties.put("level", Property.of(p -> p.keyword(k -> k)));
            properties.put("message", Property.of(p -> p.text(t -> t)));
            properties.put("response_time", Property.of(p -> p.long_(l -> l)));

            mockMappingResponse(properties);

            List<FieldInfo> fields = fieldDiscoveryService.getFields(SERVICE_ID);

            assertThat(fields).hasSize(4);
            assertThat(fields).extracting(FieldInfo::name)
                    .containsExactly("@timestamp", "level", "message", "response_time");
        }

        @Test
        @DisplayName("should mark fields as searchable based on type")
        void shouldMarkSearchability() throws Exception {
            Map<String, Property> properties = new LinkedHashMap<>();
            properties.put("level", Property.of(p -> p.keyword(k -> k)));
            properties.put("metadata", Property.of(p -> p.object(o -> o)));

            mockMappingResponse(properties);

            List<FieldInfo> fields = fieldDiscoveryService.getFields(SERVICE_ID);

            FieldInfo level = fields.stream().filter(f -> "level".equals(f.name())).findFirst().orElseThrow();
            FieldInfo metadata = fields.stream().filter(f -> "metadata".equals(f.name())).findFirst().orElseThrow();

            assertThat(level.searchable()).isTrue();
            assertThat(metadata.searchable()).isFalse();
        }

        @Test
        @DisplayName("should return sorted fields")
        void shouldReturnSortedFields() throws Exception {
            Map<String, Property> properties = new LinkedHashMap<>();
            properties.put("message", Property.of(p -> p.text(t -> t)));
            properties.put("@timestamp", Property.of(p -> p.date(d -> d)));
            properties.put("level", Property.of(p -> p.keyword(k -> k)));

            mockMappingResponse(properties);

            List<FieldInfo> fields = fieldDiscoveryService.getFields(SERVICE_ID);

            assertThat(fields).extracting(FieldInfo::name)
                    .containsExactly("@timestamp", "level", "message");
        }

        @Test
        @DisplayName("should return empty list for empty mapping")
        void shouldReturnEmptyForEmptyMapping() throws Exception {
            mockMappingResponse(Collections.emptyMap());

            List<FieldInfo> fields = fieldDiscoveryService.getFields(SERVICE_ID);

            assertThat(fields).isEmpty();
        }

        @Test
        @DisplayName("should extract nested object fields with dot notation")
        void shouldExtractNestedFields() throws Exception {
            Map<String, Property> innerProperties = new LinkedHashMap<>();
            innerProperties.put("name", Property.of(p -> p.keyword(k -> k)));

            Map<String, Property> properties = new LinkedHashMap<>();
            properties.put("host", Property.of(p -> p.object(o -> o.properties(innerProperties))));

            mockMappingResponse(properties);

            List<FieldInfo> fields = fieldDiscoveryService.getFields(SERVICE_ID);

            assertThat(fields).extracting(FieldInfo::name)
                    .contains("host", "host.name");
        }

        @Test
        @DisplayName("should use correct index name for tenant isolation")
        void shouldUseTenantIsolatedIndex() throws Exception {
            mockMappingResponse(Collections.emptyMap());

            fieldDiscoveryService.getFields(SERVICE_ID);

            verify(searchTargetResolver).resolve(SERVICE_ID, TENANT_ID);
        }
    }

    @SuppressWarnings("unchecked")
    private void mockMappingResponse(Map<String, Property> properties) throws Exception {
        TypeMapping typeMapping = mock(TypeMapping.class);
        when(typeMapping.properties()).thenReturn(properties);

        IndexMappingRecord record = mock(IndexMappingRecord.class);
        when(record.mappings()).thenReturn(typeMapping);

        GetMappingResponse mappingResponse = mock(GetMappingResponse.class);
        when(mappingResponse.result()).thenReturn(Map.of("logs-index", record));

        OpenSearchIndicesClient indicesClient = mock(OpenSearchIndicesClient.class);
        when(indicesClient.getMapping(any(java.util.function.Function.class))).thenReturn(mappingResponse);
        when(openSearchClient.indices()).thenReturn(indicesClient);
    }
}

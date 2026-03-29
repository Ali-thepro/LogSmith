package com.logsmith.search.controller;

import com.logsmith.search.config.SecurityConfig;
import com.logsmith.search.dto.response.*;
import com.logsmith.search.exception.SearchExceptionHandler;
import com.logsmith.search.service.AggregationService;
import com.logsmith.shared.security.JwtTenantExtractor;
import com.logsmith.shared.security.PermissionChecker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AggregationController.class)
@Import({SecurityConfig.class, SearchExceptionHandler.class})
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("AggregationController Tests")
class AggregationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AggregationService aggregationService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private JwtTenantExtractor jwtTenantExtractor;

    @MockitoBean(name = "auth")
    private PermissionChecker permissionChecker;

    private static final UUID SERVICE_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        lenient().when(permissionChecker.hasPermission(anyString())).thenReturn(true);
    }

    private String requestBody() {
        return """
                {"serviceId": "%s"}
                """.formatted(SERVICE_ID);
    }

    @Nested
    @DisplayName("POST /search/aggregations/histogram")
    class HistogramTests {

        @Test
        @DisplayName("should return histogram response")
        void shouldReturnHistogram() throws Exception {
            HistogramResponse response = new HistogramResponse(
                    List.of(new HistogramResponse.HistogramBucket(Instant.now(), 42)),
                    42
            );
            when(aggregationService.histogram(any(), anyString())).thenReturn(response);

            mockMvc.perform(post("/search/aggregations/histogram")
                            .param("interval", "5m")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalCount").value(42))
                    .andExpect(jsonPath("$.buckets").isArray());
        }
    }

    @Nested
    @DisplayName("POST /search/aggregations/level-distribution")
    class LevelDistributionTests {

        @Test
        @DisplayName("should return level distribution")
        void shouldReturnLevelDistribution() throws Exception {
            LevelDistributionResponse response = new LevelDistributionResponse(
                    Map.of("ERROR", 100L, "WARN", 50L), 150
            );
            when(aggregationService.levelDistribution(any())).thenReturn(response);

            mockMvc.perform(post("/search/aggregations/level-distribution")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalCount").value(150));
        }
    }

    @Nested
    @DisplayName("POST /search/aggregations/top-values")
    class TopValuesTests {

        @Test
        @DisplayName("should return top values")
        void shouldReturnTopValues() throws Exception {
            TopValuesResponse response = new TopValuesResponse(
                    "host", List.of(new TopValuesResponse.ValueCount("server-1", 200))
            );
            when(aggregationService.topValues(any(), anyString(), anyInt())).thenReturn(response);

            mockMvc.perform(post("/search/aggregations/top-values")
                            .param("field", "host")
                            .param("size", "10")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.field").value("host"))
                    .andExpect(jsonPath("$.values[0].value").value("server-1"));
        }

        @Test
        @DisplayName("should return error when field param is missing")
        void shouldReturnErrorWhenFieldMissing() throws Exception {
            mockMvc.perform(post("/search/aggregations/top-values")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody()))
                    .andExpect(status().isInternalServerError());
        }
    }

    @Nested
    @DisplayName("POST /search/aggregations/cardinality")
    class CardinalityTests {

        @Test
        @DisplayName("should return cardinality")
        void shouldReturnCardinality() throws Exception {
            CardinalityResponse response = new CardinalityResponse("host", 42);
            when(aggregationService.cardinality(any(), anyString())).thenReturn(response);

            mockMvc.perform(post("/search/aggregations/cardinality")
                            .param("field", "host")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.uniqueCount").value(42));
        }
    }

    @Nested
    @DisplayName("POST /search/aggregations/stats")
    class StatsTests {

        @Test
        @DisplayName("should return stats")
        void shouldReturnStats() throws Exception {
            StatsResponse response = new StatsResponse("response_time", 10, 500, 120.5, 12050, 100);
            when(aggregationService.stats(any(), anyString())).thenReturn(response);

            mockMvc.perform(post("/search/aggregations/stats")
                            .param("field", "response_time")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.field").value("response_time"))
                    .andExpect(jsonPath("$.min").value(10.0));
        }
    }

    @Nested
    @DisplayName("POST /search/aggregations/multi-term")
    class MultiTermTests {

        @Test
        @DisplayName("should return multi-term results")
        void shouldReturnMultiTerm() throws Exception {
            MultiTermResponse response = new MultiTermResponse(
                    "level", "status_code",
                    List.of(new MultiTermResponse.MultiTermBucket("ERROR", "500", 30))
            );
            when(aggregationService.multiTerm(any(), anyString(), anyString())).thenReturn(response);

            mockMvc.perform(post("/search/aggregations/multi-term")
                            .param("groupBy", "level")
                            .param("subGroupBy", "status_code")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.buckets[0].key").value("ERROR"));
        }
    }

    @Nested
    @DisplayName("Validation")
    class ValidationTests {

        @Test
        @DisplayName("should return 400 when serviceId is missing")
        void shouldReturn400WhenServiceIdMissing() throws Exception {
            mockMvc.perform(post("/search/aggregations/histogram")
                            .param("interval", "5m")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest());
        }
    }
}

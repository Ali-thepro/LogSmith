package com.logsmith.search.controller;

import com.logsmith.search.config.SecurityConfig;
import com.logsmith.search.dto.response.LogEntry;
import com.logsmith.search.dto.response.LogSearchResponse;
import com.logsmith.search.exception.SearchExceptionHandler;
import com.logsmith.search.service.LogSearchService;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LogSearchController.class)
@Import({SecurityConfig.class, SearchExceptionHandler.class})
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("LogSearchController Tests")
class LogSearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LogSearchService logSearchService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private JwtTenantExtractor jwtTenantExtractor;

    @MockitoBean(name = "auth")
    private PermissionChecker permissionChecker;

    @BeforeEach
    void setUp() {
        lenient().when(permissionChecker.hasPermission(anyString())).thenReturn(true);
    }

    @Nested
    @DisplayName("POST /search/logs")
    class SearchLogsTests {

        @Test
        @DisplayName("should return 200 with search results")
        void shouldReturnSearchResults() throws Exception {
            UUID serviceId = UUID.randomUUID();
            LogSearchResponse response = new LogSearchResponse(
                    List.of(new LogEntry("doc-1", Instant.now(), "INFO", "test", null, Map.of())),
                    1, false, Collections.emptyList(), 5
            );

            when(logSearchService.search(any())).thenReturn(response);

            mockMvc.perform(post("/search/logs")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"serviceId": "%s"}
                                    """.formatted(serviceId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalHits").value(1))
                    .andExpect(jsonPath("$.hasMore").value(false))
                    .andExpect(jsonPath("$.hits").isArray())
                    .andExpect(jsonPath("$.hits[0].id").value("doc-1"));
        }

        @Test
        @DisplayName("should return 400 when serviceId is missing")
        void shouldReturn400WhenServiceIdMissing() throws Exception {
            mockMvc.perform(post("/search/logs")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("GET /search/logs/{id}")
    class GetLogByIdTests {

        @Test
        @DisplayName("should return 200 with log entry")
        void shouldReturnLogEntry() throws Exception {
            UUID serviceId = UUID.randomUUID();
            LogEntry entry = new LogEntry("doc-1", Instant.parse("2026-03-01T10:00:00Z"),
                    "ERROR", "test message", null, Map.of());

            when(logSearchService.getById("doc-1", serviceId.toString())).thenReturn(entry);

            mockMvc.perform(get("/search/logs/doc-1")
                            .param("serviceId", serviceId.toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value("doc-1"))
                    .andExpect(jsonPath("$.level").value("ERROR"));
        }

        @Test
        @DisplayName("should return 404 when log not found")
        void shouldReturn404WhenNotFound() throws Exception {
            UUID serviceId = UUID.randomUUID();
            when(logSearchService.getById("missing", serviceId.toString())).thenReturn(null);

            mockMvc.perform(get("/search/logs/missing")
                            .param("serviceId", serviceId.toString()))
                    .andExpect(status().isNotFound());
        }
    }
}

package com.logsmith.retrieval.controller;

import com.logsmith.retrieval.config.SecurityConfig;
import com.logsmith.retrieval.dto.request.CreateRetrievalJobRequest;
import com.logsmith.retrieval.dto.response.RetrievalJobResponse;
import com.logsmith.retrieval.entity.RetrievalJobStatus;
import com.logsmith.retrieval.exception.RetrievalExceptionHandler;
import com.logsmith.retrieval.service.SelectiveRetrievalJobService;
import com.logsmith.shared.security.JwtTenantExtractor;
import com.logsmith.shared.security.PermissionChecker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SelectiveRetrievalController.class)
@Import({SecurityConfig.class, RetrievalExceptionHandler.class})
@AutoConfigureMockMvc(addFilters = false)
class SelectiveRetrievalControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SelectiveRetrievalJobService jobService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private JwtTenantExtractor jwtTenantExtractor;

    @MockitoBean(name = "auth")
    private PermissionChecker permissionChecker;

    @BeforeEach
    void setUp() {
        lenient().when(permissionChecker.hasPermission(any())).thenReturn(true);
    }

    @Test
    void shouldCreateJob() throws Exception {
        UUID jobId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();
        RetrievalJobResponse response = new RetrievalJobResponse(
                jobId,
                serviceId,
                "orders-api",
                RetrievalJobStatus.QUEUED,
                new RetrievalJobResponse.Progress(0, 0, 0),
                "logs-restore-v1-tenant--service-12345678",
                Instant.parse("2026-04-05T10:00:00Z"),
                Instant.parse("2026-04-05T11:00:00Z"),
                1,
                Instant.parse("2026-04-05T10:00:00Z"),
                Instant.parse("2026-04-05T11:00:00Z"),
                false,
                null
        );
        when(jobService.create(any(CreateRetrievalJobRequest.class))).thenReturn(response);

        CreateRetrievalJobRequest request = new CreateRetrievalJobRequest(
                serviceId,
                Instant.parse("2026-04-05T10:00:00Z"),
                Instant.parse("2026-04-05T11:00:00Z"),
                1,
                1000L
        );

        mockMvc.perform(post("/selective-retrieval/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.jobId").value(jobId.toString()))
                .andExpect(jsonPath("$.serviceName").value("orders-api"))
                .andExpect(jsonPath("$.status").value("QUEUED"));
    }

    @Test
    void shouldGetJob() throws Exception {
        UUID jobId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();
        RetrievalJobResponse response = new RetrievalJobResponse(
                jobId,
                serviceId,
                "orders-api",
                RetrievalJobStatus.COMPLETED,
                new RetrievalJobResponse.Progress(100, 20, 20),
                "logs-restore-v1-tenant--service-12345678",
                Instant.parse("2026-04-05T10:00:00Z"),
                Instant.parse("2026-04-05T11:00:00Z"),
                1,
                Instant.parse("2026-04-05T10:00:00Z"),
                Instant.parse("2026-04-05T11:00:00Z"),
                false,
                null
        );
        when(jobService.get(jobId)).thenReturn(response);

        mockMvc.perform(get("/selective-retrieval/jobs/{jobId}", jobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serviceName").value("orders-api"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }
}

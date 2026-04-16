package com.logsmith.retrieval.integration;

import com.logsmith.retrieval.dto.request.CreateRetrievalJobRequest;
import com.logsmith.retrieval.dto.response.RetrievalJobListResponse;
import com.logsmith.retrieval.dto.response.RetrievalJobResponse;
import com.logsmith.retrieval.service.SelectiveRetrievalJobService;
import com.logsmith.shared.security.TenantContext;
import com.logsmith.shared.security.TenantContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import software.amazon.awssdk.services.s3.S3Client;

import java.time.Instant;
import java.util.Collections;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("integration")
class SelectiveRetrievalJobServiceIntegrationTest {

    @Autowired
    private SelectiveRetrievalJobService jobService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private OpenSearchClient openSearchClient;

    @MockitoBean
    private S3Client s3Client;

    private UUID tenantId;
    private UUID serviceId;
    private UUID userId;
    private String keycloakOrgId;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        serviceId = UUID.randomUUID();
        userId = UUID.randomUUID();
        keycloakOrgId = UUID.randomUUID().toString();

        jdbcTemplate.update(
                "insert into tenants (id, keycloak_org_id) values (?, ?)",
                tenantId, keycloakOrgId
        );
        jdbcTemplate.update(
                "insert into services (id, tenant_id, name) values (?, ?, ?)",
                serviceId, tenantId, "integration-service"
        );

        TenantContextHolder.setContext(new TenantContext(
                keycloakOrgId,
                "tenant-alias",
                userId.toString(),
                "user@example.com",
                Collections.emptyList(),
                java.util.List.of("OWNER"),
                Set.of("retrieval:restore", "retrieval:read")
        ));
    }

    @AfterEach
    void tearDown() {
        TenantContextHolder.clear();
    }

    @Test
    void shouldCreateAndListRetrievalJobs() {
        RetrievalJobResponse created = jobService.create(new CreateRetrievalJobRequest(
                serviceId,
                Instant.parse("2026-04-05T10:00:00Z"),
                Instant.parse("2026-04-05T12:00:00Z"),
                2,
                100L
        ));

        assertThat(created.status().name()).isEqualTo("QUEUED");
        assertThat(created.serviceId()).isEqualTo(serviceId);

        RetrievalJobListResponse list = jobService.list(serviceId, "QUEUED", 0, 20);
        assertThat(list.items()).hasSize(1);
        assertThat(list.items().getFirst().jobId()).isEqualTo(created.jobId());
    }
}

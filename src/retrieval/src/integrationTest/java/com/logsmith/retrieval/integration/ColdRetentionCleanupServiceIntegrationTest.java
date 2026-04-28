package com.logsmith.retrieval.integration;

import com.logsmith.retrieval.entity.ColdRetentionCleanupRun;
import com.logsmith.retrieval.entity.ColdRetentionCleanupStatus;
import com.logsmith.retrieval.repository.ColdRetentionCleanupRunRepository;
import com.logsmith.retrieval.service.ColdRetentionCleanupService;
import com.logsmith.retrieval.service.S3ArchiveScanner;
import com.logsmith.retrieval.service.S3RetentionDeletionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch.indices.OpenSearchIndicesClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import software.amazon.awssdk.services.s3.S3Client;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("integration")
class ColdRetentionCleanupServiceIntegrationTest {

    @Autowired
    private ColdRetentionCleanupService coldRetentionCleanupService;

    @Autowired
    private ColdRetentionCleanupRunRepository runRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private OpenSearchClient openSearchClient;

    @MockitoBean
    private S3Client s3Client;

    @MockitoBean
    private S3ArchiveScanner s3ArchiveScanner;

    @MockitoBean
    private S3RetentionDeletionService s3RetentionDeletionService;

    private UUID tenantId;
    private OpenSearchIndicesClient openSearchIndicesClient;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from cold_retention_cleanup_runs");
        jdbcTemplate.update("delete from tenants");
        tenantId = UUID.randomUUID();
        jdbcTemplate.update(
                "insert into tenants (id, keycloak_org_id, cold_retention_days, is_active) values (?, ?, ?, ?)",
                tenantId, UUID.randomUUID().toString(), 30, true
        );
        openSearchIndicesClient = mock(OpenSearchIndicesClient.class);
        when(openSearchClient.indices()).thenReturn(openSearchIndicesClient);
    }

    @Test
    void shouldCreateCompletedRunWhenDeletionSucceeds() throws Exception {
        when(s3ArchiveScanner.listTenantObjectsOlderThan(eq(tenantId.toString()), any(Instant.class)))
                .thenReturn(List.of(
                        "topics/logs.normalised." + tenantId + ".svc/year=2026/month=01/day=01/hour=01/file.json"
                ));
        when(s3RetentionDeletionService.deleteWithRetry(any()))
                .thenReturn(new S3RetentionDeletionService.DeletionResult(1, 0, List.of()));

        coldRetentionCleanupService.runSweep();

        List<ColdRetentionCleanupRun> runs = runRepository.findAll();
        assertThat(runs).hasSize(1);
        ColdRetentionCleanupRun run = runs.getFirst();
        assertThat(run.getTenantId()).isEqualTo(tenantId);
        assertThat(run.getStatus()).isEqualTo(ColdRetentionCleanupStatus.COMPLETED);
        assertThat(run.getObjectsScanned()).isEqualTo(1);
        assertThat(run.getObjectsDeleted()).isEqualTo(1);
        verify(openSearchIndicesClient, atLeastOnce()).delete(any(java.util.function.Function.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldDeleteOnlyTenantScopedKeys() {
        when(s3ArchiveScanner.listTenantObjectsOlderThan(eq(tenantId.toString()), any(Instant.class)))
                .thenReturn(List.of(
                        "topics/logs.normalised." + tenantId + ".svc/year=2026/month=01/day=01/hour=01/file-a.json",
                        "topics/logs.normalised.other-tenant.svc/year=2026/month=01/day=01/hour=01/file-b.json"
                ));
        when(s3RetentionDeletionService.deleteWithRetry(any()))
                .thenReturn(new S3RetentionDeletionService.DeletionResult(1, 0, List.of()));

        coldRetentionCleanupService.runSweep();

        var captor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(s3RetentionDeletionService, atLeastOnce()).deleteWithRetry(captor.capture());
        List<String> deletedKeys = captor.getValue();
        assertThat(deletedKeys).hasSize(1);
        assertThat(deletedKeys.getFirst()).contains(tenantId.toString());
    }
}

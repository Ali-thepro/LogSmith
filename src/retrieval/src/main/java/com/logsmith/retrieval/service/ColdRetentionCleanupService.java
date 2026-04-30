package com.logsmith.retrieval.service;

import com.logsmith.retrieval.config.RetrievalProperties;
import com.logsmith.retrieval.entity.ColdRetentionCleanupRun;
import com.logsmith.retrieval.entity.ColdRetentionCleanupStatus;
import com.logsmith.retrieval.repository.ColdRetentionCleanupRunRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ColdRetentionCleanupService {

    private static final Set<ColdRetentionCleanupStatus> ACTIVE_STATUSES =
            EnumSet.of(ColdRetentionCleanupStatus.QUEUED, ColdRetentionCleanupStatus.RUNNING);

    private final TenantRetentionPolicyReader policyReader;
    private final S3ArchiveScanner s3ArchiveScanner;
    private final S3RetentionDeletionService deletionService;
    private final OpenSearchClient openSearchClient;
    private final ColdRetentionCleanupRunRepository runRepository;
    private final RetrievalProperties properties;

    public void runSweep() {
        if (!properties.retentionCleanup().enabled()) {
            return;
        }

        List<TenantRetentionPolicyReader.TenantRetentionPolicy> policies = policyReader.readActivePolicies();
        int globalLimit = Math.max(1, properties.retentionCleanup().globalConcurrency());
        List<TenantRetentionPolicyReader.TenantRetentionPolicy> targetPolicies = policies.stream()
                .limit(globalLimit)
                .toList();

        for (TenantRetentionPolicyReader.TenantRetentionPolicy policy : targetPolicies) {
            if (runRepository.existsByTenantIdAndStatusIn(policy.tenantId(), ACTIVE_STATUSES)) {
                continue;
            }
            executeTenantRun(policy);
        }
    }

    private void executeTenantRun(TenantRetentionPolicyReader.TenantRetentionPolicy policy) {
        Instant now = Instant.now();
        Instant cutoff = now.minusSeconds(policy.coldRetentionDays() * 86400L);
        ColdRetentionCleanupRun run = new ColdRetentionCleanupRun();
        run.setId(UUID.randomUUID());
        run.setTenantId(policy.tenantId());
        run.setStatus(ColdRetentionCleanupStatus.RUNNING);
        run.setCutoffTime(cutoff);
        run.setStartedAt(now);
        runRepository.save(run);

        try {
            List<String> candidates = s3ArchiveScanner.listTenantObjectsOlderThan(policy.tenantId().toString(), cutoff).stream()
                    .filter(k -> S3ArchiveScanner.isTenantScopedKey(k, policy.tenantId().toString()))
                    .toList();

            run.setObjectsScanned(candidates.size());
            S3RetentionDeletionService.DeletionResult result = deletionService.deleteWithRetry(candidates);
            run.setObjectsDeleted(result.deletedCount());
            run.setObjectsSkipped(run.getObjectsScanned() - run.getObjectsDeleted());
            if (result.failedCount() > 0) {
                run.setStatus(ColdRetentionCleanupStatus.FAILED);
                run.setRetryCount(run.getRetryCount() + 1);
                run.setErrorMessage(String.join("; ", result.errors()));
            } else {
                deleteServiceIndices(policy.tenantId().toString(), candidates);
                run.setStatus(ColdRetentionCleanupStatus.COMPLETED);
            }
        } catch (Exception ex) {
            run.setStatus(ColdRetentionCleanupStatus.FAILED);
            run.setRetryCount(run.getRetryCount() + 1);
            run.setErrorMessage(ex.getMessage());
            log.warn("Cold retention cleanup failed for tenant {}: {}", policy.tenantId(), ex.getMessage());
        } finally {
            run.setCompletedAt(Instant.now());
            runRepository.save(run);
            log.info("Cold retention cleanup tenant={} run={} status={} scanned={} deleted={} skipped={}",
                    policy.tenantId(),
                    run.getId(),
                    run.getStatus(),
                    run.getObjectsScanned(),
                    run.getObjectsDeleted(),
                    run.getObjectsSkipped());
        }
    }

    private void deleteServiceIndices(String tenantId, List<String> s3Keys) {
        Set<String> serviceIds = s3Keys.stream()
                .map(key -> S3ArchiveScanner.extractServiceId(key, tenantId))
                .filter(serviceId -> serviceId != null && !serviceId.isBlank())
                .collect(Collectors.toSet());

        for (String serviceId : serviceIds) {
            String indexName = "logs-" + tenantId + "--" + serviceId;
            try {
                openSearchClient.indices().delete(d -> d.index(indexName));
            } catch (Exception ex) {
                String message = ex.getMessage() == null ? "" : ex.getMessage();
                if (!message.contains("index_not_found_exception")) {
                    throw new IllegalStateException("Failed deleting OpenSearch index " + indexName, ex);
                }
            }
        }
    }
}

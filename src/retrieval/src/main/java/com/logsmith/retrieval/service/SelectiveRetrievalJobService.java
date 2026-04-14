package com.logsmith.retrieval.service;

import com.logsmith.retrieval.config.RetrievalProperties;
import com.logsmith.retrieval.dto.request.CreateRetrievalJobRequest;
import com.logsmith.retrieval.dto.request.RetrievalSearchRequest;
import com.logsmith.retrieval.dto.response.RetrievalJobListResponse;
import com.logsmith.retrieval.dto.response.RetrievalJobResponse;
import com.logsmith.retrieval.dto.response.RetrievalSearchResponse;
import com.logsmith.retrieval.entity.RetrievalJobStatus;
import com.logsmith.retrieval.entity.ServiceLookup;
import com.logsmith.retrieval.entity.SelectiveRetrievalJob;
import com.logsmith.retrieval.entity.TenantLookup;
import com.logsmith.retrieval.exception.RetrievalApiException;
import com.logsmith.retrieval.repository.SelectiveRetrievalJobRepository;
import com.logsmith.retrieval.repository.ServiceLookupRepository;
import com.logsmith.retrieval.repository.TenantLookupRepository;
import com.logsmith.shared.security.TenantContextHolder;
import lombok.RequiredArgsConstructor;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch._types.SortOrder;
import org.opensearch.client.opensearch.core.SearchResponse;
import org.opensearch.client.opensearch.core.search.Hit;
import org.opensearch.client.json.JsonData;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SelectiveRetrievalJobService {

    private final TenantLookupRepository tenantLookupRepository;
    private final ServiceLookupRepository serviceLookupRepository;
    private final SelectiveRetrievalJobRepository jobRepository;
    private final RetrievalLimitPolicy retrievalLimitPolicy;
    private final RetrievalProperties properties;
    private final JobOwnershipGuard ownershipGuard;
    private final OpenSearchClient openSearchClient;

    @Transactional
    public RetrievalJobResponse create(CreateRetrievalJobRequest request) {
        retrievalLimitPolicy.validateCreateRequest(request.from(), request.to(), request.ttlHours(), request.maxRecords());

        UUID tenantId = resolveTenantId();
        validateServiceBelongsToTenant(request.serviceId(), tenantId);
        validateConcurrentLimits(tenantId);

        SelectiveRetrievalJob job = new SelectiveRetrievalJob();
        UUID jobId = UUID.randomUUID();
        Instant now = Instant.now();
        job.setId(jobId);
        job.setTenantId(tenantId);
        job.setServiceId(request.serviceId());
        job.setRequestedByUserId(parseCurrentUserId());
        job.setStatus(RetrievalJobStatus.QUEUED);
        job.setFromTs(request.from());
        job.setToTs(request.to());
        job.setTtlHours(request.ttlHours());
        job.setMaxRecords(request.maxRecords() != null ? request.maxRecords() : properties.limits().maxRecordsDefault());
        job.setRestoreIndex(buildRestoreIndexName(tenantId, request.serviceId(), jobId));
        job.setExpiresAt(now.plus(request.ttlHours(), ChronoUnit.HOURS));
        job.setLastHeartbeatAt(now);
        jobRepository.save(job);

        return toResponse(job);
    }

    @Transactional(readOnly = true)
    public RetrievalJobResponse get(UUID jobId) {
        SelectiveRetrievalJob job = getAccessibleJob(jobId);
        return toResponse(job);
    }

    @Transactional(readOnly = true)
    public RetrievalJobListResponse list(UUID serviceId, String status, int page, int size) {
        UUID tenantId = resolveTenantId();
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Order.desc("createdAt")));
        List<RetrievalJobStatus> statuses = parseStatuses(status);

        Page<SelectiveRetrievalJob> result;
        if (serviceId != null && statuses != null) {
            result = jobRepository.findByTenantIdAndServiceIdAndStatusIn(tenantId, serviceId, statuses, pageable);
        } else if (serviceId != null) {
            result = jobRepository.findByTenantIdAndServiceId(tenantId, serviceId, pageable);
        } else if (statuses != null) {
            result = jobRepository.findByTenantIdAndStatusIn(tenantId, statuses, pageable);
        } else {
            result = jobRepository.findByTenantId(tenantId, pageable);
        }

        List<RetrievalJobResponse> items = result.getContent().stream()
                .filter(this::isOwnerOrAdmin)
                .map(this::toResponse)
                .toList();

        return new RetrievalJobListResponse(items, page, size, result.getTotalElements());
    }

    @Transactional
    public RetrievalJobResponse cancel(UUID jobId) {
        SelectiveRetrievalJob job = getAccessibleJob(jobId);
        if (job.getStatus() != RetrievalJobStatus.QUEUED && job.getStatus() != RetrievalJobStatus.RUNNING) {
            throw new RetrievalApiException(HttpStatus.BAD_REQUEST, "Only QUEUED or RUNNING jobs can be cancelled");
        }
        job.setCancellationRequested(true);
        job.setStatus(RetrievalJobStatus.CANCELLING);
        return toResponse(jobRepository.save(job));
    }

    @Transactional(readOnly = true)
    public RetrievalSearchResponse search(UUID jobId, RetrievalSearchRequest request) {
        SelectiveRetrievalJob job = getAccessibleJob(jobId);

        if (job.getStatus() != RetrievalJobStatus.COMPLETED
                && job.getStatus() != RetrievalJobStatus.DELETING
                && job.getStatus() != RetrievalJobStatus.DELETE_FAILED) {
            throw new RetrievalApiException(HttpStatus.BAD_REQUEST, "Job is not searchable in current state");
        }

        int page = request.page() != null ? Math.max(request.page(), 0) : 0;
        int size = request.size() != null ? Math.min(Math.max(request.size(), 1), 1000) : 100;
        Instant from = request.from() != null ? request.from() : job.getFromTs();
        Instant to = request.to() != null ? request.to() : job.getToTs();
        if (from.isBefore(job.getFromTs()) || to.isAfter(job.getToTs()) || !from.isBefore(to)) {
            throw new RetrievalApiException(HttpStatus.BAD_REQUEST, "Search window must be inside job time window");
        }
        String query = request.query() == null ? "" : request.query();

        try {
            SearchResponse<Map> response = openSearchClient.search(s -> s
                            .index(job.getRestoreIndex())
                            .from(page * size)
                            .size(size)
                            .sort(so -> so.field(f -> f.field("@timestamp").order(SortOrder.Desc)))
                            .query(q -> q.bool(b -> {
                                b.filter(f -> f.range(r -> r
                                        .field("@timestamp")
                                        .gte(JsonData.of(from.toString()))
                                        .lte(JsonData.of(to.toString()))
                                ));
                                if (!query.isBlank()) {
                                    b.must(m -> m.queryString(qs -> qs.query(query).defaultField("message").lenient(true)));
                                }
                                return b;
                            })),
                    Map.class
            );

            List<Map<String, Object>> hits = new ArrayList<>();
            for (Hit<Map> hit : response.hits().hits()) {
                Map<String, Object> src = hit.source();
                if (src == null) {
                    continue;
                }
                src.put("_id", hit.id());
                hits.add(src);
            }

            long total = response.hits().total() != null ? response.hits().total().value() : hits.size();
            return new RetrievalSearchResponse(total, page, size, hits);
        } catch (Exception e) {
            throw new RetrievalApiException(HttpStatus.BAD_REQUEST, "Failed to query restore index: " + e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public SelectiveRetrievalJob getAccessibleJob(UUID jobId) {
        UUID tenantId = resolveTenantId();
        SelectiveRetrievalJob job = jobRepository.findByIdAndTenantId(jobId, tenantId)
                .orElseThrow(() -> new RetrievalApiException(HttpStatus.NOT_FOUND, "Retrieval job not found"));
        ownershipGuard.assertCanAccess(job);
        return job;
    }

    private UUID resolveTenantId() {
        String keycloakOrgId = TenantContextHolder.getTenantId();
        if (keycloakOrgId == null || keycloakOrgId.isBlank()) {
            throw new RetrievalApiException(HttpStatus.BAD_REQUEST, "Missing tenant context");
        }
        TenantLookup tenant = tenantLookupRepository.findByKeycloakOrgId(keycloakOrgId)
                .orElseThrow(() -> new RetrievalApiException(HttpStatus.BAD_REQUEST, "Tenant not found for keycloak org"));
        return tenant.getId();
    }

    private UUID parseCurrentUserId() {
        String userId = TenantContextHolder.getUserId();
        if (userId == null || userId.isBlank()) {
            throw new RetrievalApiException(HttpStatus.BAD_REQUEST, "Missing user context");
        }
        try {
            return UUID.fromString(userId);
        } catch (IllegalArgumentException ex) {
            throw new RetrievalApiException(HttpStatus.BAD_REQUEST, "Invalid user identifier in token");
        }
    }

    private void validateServiceBelongsToTenant(UUID serviceId, UUID tenantId) {
        if (!serviceLookupRepository.existsByIdAndTenantId(serviceId, tenantId)) {
            throw new RetrievalApiException(HttpStatus.BAD_REQUEST, "serviceId does not belong to the tenant");
        }
    }

    private void validateConcurrentLimits(UUID tenantId) {
        List<RetrievalJobStatus> active = List.of(RetrievalJobStatus.QUEUED, RetrievalJobStatus.RUNNING);
        long tenantActive = jobRepository.countByTenantIdAndStatusIn(tenantId, active);
        long globalActive = jobRepository.countByStatusIn(active);

        if (tenantActive >= properties.limits().maxConcurrentRunningPerTenant()) {
            throw new RetrievalApiException(HttpStatus.TOO_MANY_REQUESTS, "Maximum concurrent retrieval jobs reached for this tenant");
        }
        if (globalActive >= properties.limits().maxConcurrentRunningGlobal()) {
            throw new RetrievalApiException(HttpStatus.TOO_MANY_REQUESTS, "System retrieval capacity reached, try again later");
        }
    }

    private List<RetrievalJobStatus> parseStatuses(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        try {
            return Arrays.stream(status.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isBlank())
                    .map(String::toUpperCase)
                    .map(RetrievalJobStatus::valueOf)
                    .collect(Collectors.toList());
        } catch (IllegalArgumentException ex) {
            throw new RetrievalApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
        }
    }

    private boolean isOwnerOrAdmin(SelectiveRetrievalJob job) {
        String userId = TenantContextHolder.getUserId();
        if (userId == null || userId.isBlank()) {
            return false;
        }
        return TenantContextHolder.isAdmin() || UUID.fromString(userId).equals(job.getRequestedByUserId());
    }

    private RetrievalJobResponse toResponse(SelectiveRetrievalJob job) {
        String serviceName = serviceLookupRepository.findByIdAndTenantId(job.getServiceId(), job.getTenantId())
                .map(ServiceLookup::getName)
                .orElse(job.getServiceId().toString());

        return new RetrievalJobResponse(
                job.getId(),
                job.getServiceId(),
                serviceName,
                job.getStatus(),
                new RetrievalJobResponse.Progress(job.getRecordsScanned(), job.getRecordsMatched(), job.getRecordsIndexed()),
                job.getRestoreIndex(),
                job.getFromTs(),
                job.getToTs(),
                job.getTtlHours(),
                job.getCreatedAt(),
                job.getExpiresAt(),
                job.isTruncated(),
                job.getErrorMessage()
        );
    }

    private String buildRestoreIndexName(UUID tenantId, UUID serviceId, UUID jobId) {
        String shortJob = jobId.toString().substring(0, 8);
        return "logs-restore-v1-" + tenantId + "--" + serviceId + "-" + shortJob;
    }
}

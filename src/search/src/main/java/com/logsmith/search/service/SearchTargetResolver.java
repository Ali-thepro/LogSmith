package com.logsmith.search.service;

import com.logsmith.search.config.RetrievalClientProperties;
import com.logsmith.search.exception.InvalidQueryException;
import com.logsmith.search.exception.ServiceUnavailableException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class SearchTargetResolver {
    private static final String RESTORE_PREFIX = "restore:";
    private static final Set<String> SEARCHABLE_RESTORE_STATUSES = Set.of("COMPLETED", "DELETING", "DELETE_FAILED");

    private final QueryBuilderService queryBuilderService;
    private final RestClient retrievalRestClient;

    public SearchTargetResolver(
            QueryBuilderService queryBuilderService,
            RetrievalClientProperties retrievalClientProperties
    ) {
        this.queryBuilderService = queryBuilderService;
        this.retrievalRestClient = RestClient.builder()
                .baseUrl(retrievalClientProperties.baseUrl())
                .build();
    }

    public ResolvedSearchTarget resolve(String serviceTarget, String postgresTenantId) {
        if (serviceTarget == null || serviceTarget.isBlank()) {
            throw new InvalidQueryException("serviceId is required");
        }

        if (!serviceTarget.startsWith(RESTORE_PREFIX)) {
            return new ResolvedSearchTarget(
                    serviceTarget,
                    queryBuilderService.buildIndexName(postgresTenantId, serviceTarget),
                    false
            );
        }

        UUID jobId = parseRestoreJobId(serviceTarget);
        RetrievalJobInfo job = fetchJob(jobId);

        if (!SEARCHABLE_RESTORE_STATUSES.contains(job.status())) {
            throw new InvalidQueryException("Restored archive is not searchable in current state");
        }
        if (job.restoreIndex() == null || job.restoreIndex().isBlank()) {
            throw new InvalidQueryException("Restored archive index is unavailable");
        }

        return new ResolvedSearchTarget(serviceTarget, job.restoreIndex(), true);
    }

    private UUID parseRestoreJobId(String serviceTarget) {
        String rawJobId = serviceTarget.substring(RESTORE_PREFIX.length()).trim();
        if (rawJobId.isBlank()) {
            throw new InvalidQueryException("Invalid restore target format");
        }
        try {
            return UUID.fromString(rawJobId);
        } catch (IllegalArgumentException ex) {
            throw new InvalidQueryException("Invalid restore target job ID");
        }
    }

    private RetrievalJobInfo fetchJob(UUID jobId) {
        HttpServletRequest request = currentRequest();
        try {
            return retrievalRestClient.get()
                    .uri("/selective-retrieval/jobs/{jobId}", jobId)
                    .headers(headers -> {
                        copyHeader(request, headers, HttpHeaders.AUTHORIZATION);
                        copyHeader(request, headers, "X-Tenant-Id");
                        copyHeader(request, headers, "X-Postgres-Tenant-Id");
                        headers.set(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);
                    })
                    .retrieve()
                    .body(RetrievalJobInfo.class);
        } catch (RestClientResponseException ex) {
            if (ex.getStatusCode().value() == 403 || ex.getStatusCode().value() == 404) {
                throw new InvalidQueryException("Restored archive not found or inaccessible");
            }
            log.error("Failed to resolve restored archive job {}: {}", jobId, ex.getMessage());
            throw new ServiceUnavailableException("Unable to resolve restored archive target");
        } catch (Exception ex) {
            log.error("Failed to call retrieval service for job {}", jobId, ex);
            throw new ServiceUnavailableException("Retrieval service unavailable");
        }
    }

    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            throw new ServiceUnavailableException("Request context unavailable");
        }
        return attributes.getRequest();
    }

    private void copyHeader(HttpServletRequest request, HttpHeaders headers, String name) {
        String value = request.getHeader(name);
        if (value != null && !value.isBlank()) {
            headers.set(name, value);
        }
    }

    public record ResolvedSearchTarget(
            String serviceTarget,
            String indexName,
            boolean restored
    ) {
    }

    private record RetrievalJobInfo(
            String restoreIndex,
            String status
    ) {
    }
}

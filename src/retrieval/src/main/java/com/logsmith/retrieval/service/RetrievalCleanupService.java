package com.logsmith.retrieval.service;

import com.logsmith.retrieval.config.RetrievalProperties;
import com.logsmith.retrieval.entity.RetrievalJobStatus;
import com.logsmith.retrieval.entity.SelectiveRetrievalJob;
import com.logsmith.retrieval.repository.SelectiveRetrievalJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class RetrievalCleanupService {

    private final SelectiveRetrievalJobRepository jobRepository;
    private final OpenSearchClient openSearchClient;
    private final RetrievalProperties properties;

    @Transactional
    public void runCleanupSweeps() {
        sweepExpiredCompletedJobs();
        retryDeleteFailedJobs();
        sweepFailedJobsAfterGracePeriod();
        recoverStaleRunningJobs();
    }

    private void sweepExpiredCompletedJobs() {
        List<SelectiveRetrievalJob> jobs = jobRepository.findExpiredByStatus(RetrievalJobStatus.COMPLETED, Instant.now());
        for (SelectiveRetrievalJob job : jobs) {
            deleteIndexAndFinalize(job, false);
        }
    }

    private void retryDeleteFailedJobs() {
        Instant before = Instant.now().minusSeconds(properties.cleanup().retryIntervalMinutes() * 60L);
        List<SelectiveRetrievalJob> jobs = jobRepository.findDeleteFailedBefore(RetrievalJobStatus.DELETE_FAILED, before);
        for (SelectiveRetrievalJob job : jobs) {
            deleteIndexAndFinalize(job, true);
        }
    }

    private void sweepFailedJobsAfterGracePeriod() {
        Instant before = Instant.now().minusSeconds(properties.cleanup().failedGraceHours() * 3600L);
        List<SelectiveRetrievalJob> jobs = jobRepository.findByStatusUpdatedBefore(RetrievalJobStatus.FAILED, before);
        for (SelectiveRetrievalJob job : jobs) {
            deleteIndexAndFinalize(job, false);
        }
    }

    private void recoverStaleRunningJobs() {
        Instant before = Instant.now().minusSeconds(properties.worker().leaseTimeoutMinutes() * 60L);
        List<SelectiveRetrievalJob> jobs = jobRepository.findStaleRunningJobs(RetrievalJobStatus.RUNNING, before);
        for (SelectiveRetrievalJob job : jobs) {
            if (job.getRetryCount() < properties.worker().maxRetries()) {
                job.setStatus(RetrievalJobStatus.QUEUED);
                job.setRetryCount(job.getRetryCount() + 1);
            } else {
                job.setStatus(RetrievalJobStatus.FAILED);
                job.setErrorMessage("Worker lease expired after " + properties.worker().maxRetries() + " retries");
            }
            jobRepository.save(job);
        }
    }

    private void deleteIndexAndFinalize(SelectiveRetrievalJob job, boolean fromDeleteFailedRetry) {
        try {
            job.setStatus(RetrievalJobStatus.DELETING);
            jobRepository.save(job);
            try {
                openSearchClient.indices().delete(d -> d.index(job.getRestoreIndex()));
            } catch (Exception ex) {
                String message = ex.getMessage() == null ? "" : ex.getMessage();
                if (!message.contains("index_not_found_exception")) {
                    throw ex;
                }
            }

            if (fromDeleteFailedRetry && job.isCancellationRequested()) {
                job.setStatus(RetrievalJobStatus.CANCELLED);
            } else {
                job.setStatus(RetrievalJobStatus.EXPIRED);
            }
            job.setDeleteAttemptedAt(Instant.now());
            job.setDeleteErrorMessage(null);
            jobRepository.save(job);
        } catch (Exception ex) {
            log.warn("Failed deleting restore index {} for job {}: {}", job.getRestoreIndex(), job.getId(), ex.getMessage());
            job.setStatus(RetrievalJobStatus.DELETE_FAILED);
            job.setRetryCount(job.getRetryCount() + 1);
            job.setDeleteAttemptedAt(Instant.now());
            job.setDeleteErrorMessage(ex.getMessage());
            jobRepository.save(job);
        }
    }
}

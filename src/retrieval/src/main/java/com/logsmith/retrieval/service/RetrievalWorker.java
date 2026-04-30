package com.logsmith.retrieval.service;

import com.logsmith.retrieval.config.RetrievalProperties;
import com.logsmith.retrieval.entity.RetrievalJobStatus;
import com.logsmith.retrieval.entity.SelectiveRetrievalJob;
import com.logsmith.retrieval.metrics.RetrievalMetrics;
import com.logsmith.retrieval.repository.SelectiveRetrievalJobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class RetrievalWorker {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    private final SelectiveRetrievalJobRepository jobRepository;
    private final OpenSearchClient openSearchClient;
    private final S3ArchiveScanner s3ArchiveScanner;
    private final OpenSearchBulkIndexer bulkIndexer;
    private final RestoreDocumentIdFactory idFactory;
    private final SourceCursorCodec sourceCursorCodec;
    private final JsonMapper jsonMapper;
    private final RetrievalProperties properties;
    private final RetrievalMetrics retrievalMetrics;

    public void processNextJob() {
        Optional<UUID> jobId = claimNextQueuedJob();
        jobId.ifPresent(this::runJob);
    }

    @Transactional
    protected Optional<UUID> claimNextQueuedJob() {
        Optional<SelectiveRetrievalJob> maybeJob = jobRepository.claimNextQueuedJob();
        if (maybeJob.isEmpty()) {
            return Optional.empty();
        }

        SelectiveRetrievalJob job = maybeJob.get();
        job.setStatus(RetrievalJobStatus.RUNNING);
        job.setStartedAt(Instant.now());
        job.setLastHeartbeatAt(Instant.now());
        jobRepository.save(job);
        return Optional.of(job.getId());
    }

    protected void runJob(UUID jobId) {
        SelectiveRetrievalJob job = jobRepository.findById(jobId).orElse(null);
        if (job == null) {
            return;
        }

        retrievalMetrics.jobStarted();
        try {
            createRestoreIndexIfMissing(job.getRestoreIndex());
            SourceCursor cursor = sourceCursorCodec.fromJson(job.getSourceCursor());
            List<String> objectKeys = s3ArchiveScanner.listCandidateObjects(
                    job.getTenantId().toString(),
                    job.getServiceId().toString(),
                    job.getFromTs(),
                    job.getToTs()
            );

            List<OpenSearchBulkIndexer.IndexDocument> batch = new ArrayList<>();
            for (String key : objectKeys) {
                if (shouldSkipObject(cursor, key)) {
                    continue;
                }

                if (isCancellationRequested(job.getId())) {
                    handleCancellation(job.getId());
                    return;
                }

                s3ArchiveScanner.streamObjectLines(key, (objectKey, lineNo, line) -> {
                    if (shouldSkipLine(cursor, objectKey, lineNo)) {
                        return;
                    }

                    processLine(jobId, objectKey, lineNo, line, batch);
                    if (batch.size() >= properties.worker().bulkBatchSize()) {
                        flushBatch(jobId, batch, objectKey, lineNo);
                    }
                });
            }

            if (!batch.isEmpty()) {
                flushBatch(jobId, batch, null, -1);
            }

            SelectiveRetrievalJob finalJob = jobRepository.findById(jobId).orElseThrow();
            if (finalJob.isCancellationRequested()) {
                handleCancellation(jobId);
                return;
            }

            finalJob.setStatus(RetrievalJobStatus.COMPLETED);
            finalJob.setCompletedAt(Instant.now());
            jobRepository.save(finalJob);
        } catch (Exception ex) {
            log.error("Retrieval worker failed for job {}", jobId, ex);
            SelectiveRetrievalJob failed = jobRepository.findById(jobId).orElse(null);
            if (failed != null) {
                failed.setStatus(RetrievalJobStatus.FAILED);
                failed.setErrorMessage(summarizeError(ex));
                failed.setCompletedAt(Instant.now());
                jobRepository.save(failed);
            }
        } finally {
            retrievalMetrics.jobFinished();
        }
    }

    private void processLine(UUID jobId, String objectKey, long lineNo, String line,
                             List<OpenSearchBulkIndexer.IndexDocument> batch) throws Exception {
        SelectiveRetrievalJob job = jobRepository.findById(jobId).orElseThrow();
        job.setRecordsScanned(job.getRecordsScanned() + 1);

        Map<String, Object> doc = jsonMapper.readValue(line, MAP_TYPE);
        String tenantId = String.valueOf(doc.get("tenant_id"));
        String serviceId = String.valueOf(doc.get("service_id"));
        String timestamp = String.valueOf(doc.get("@timestamp"));

        if (!job.getTenantId().toString().equals(tenantId) || !job.getServiceId().toString().equals(serviceId)) {
            jobRepository.save(job);
            return;
        }

        Instant ts;
        try {
            ts = Instant.parse(timestamp);
        } catch (Exception ignored) {
            jobRepository.save(job);
            return;
        }

        if (ts.isBefore(job.getFromTs()) || ts.isAfter(job.getToTs())) {
            jobRepository.save(job);
            return;
        }

        if (job.getMaxRecords() != null && job.getRecordsIndexed() >= job.getMaxRecords()) {
            job.setTruncated(true);
            jobRepository.save(job);
            return;
        }

        job.setRecordsMatched(job.getRecordsMatched() + 1);

        String raw = String.valueOf(doc.get("raw"));
        String id = idFactory.generate(tenantId, serviceId, timestamp, raw, objectKey, lineNo);
        batch.add(new OpenSearchBulkIndexer.IndexDocument(id, doc));
        jobRepository.save(job);
    }

    private void flushBatch(UUID jobId, List<OpenSearchBulkIndexer.IndexDocument> batch, String objectKey, long lineNo) throws Exception {
        SelectiveRetrievalJob job = jobRepository.findById(jobId).orElseThrow();
        bulkIndexer.bulkIndex(job.getRestoreIndex(), batch, properties.worker().maxRetries());
        job.setRecordsIndexed(job.getRecordsIndexed() + batch.size());
        job.setLastHeartbeatAt(Instant.now());
        if (objectKey != null && lineNo > 0) {
            job.setSourceCursor(sourceCursorCodec.toJson(new SourceCursor(objectKey, lineNo, Instant.now())));
        }
        jobRepository.save(job);
        batch.clear();
    }

    private void createRestoreIndexIfMissing(String indexName) throws Exception {
        boolean exists = openSearchClient.indices().exists(e -> e.index(indexName)).value();
        if (!exists) {
            openSearchClient.indices().create(c -> c.index(indexName));
        }
    }

    private boolean shouldSkipObject(SourceCursor cursor, String key) {
        return cursor != null && key.compareTo(cursor.objectKey()) < 0;
    }

    private boolean shouldSkipLine(SourceCursor cursor, String key, long lineNo) {
        return cursor != null && key.equals(cursor.objectKey()) && lineNo <= cursor.lineNo();
    }

    private boolean isCancellationRequested(UUID jobId) {
        return jobRepository.findById(jobId).map(SelectiveRetrievalJob::isCancellationRequested).orElse(false);
    }


    private static String summarizeError(Throwable ex) {
        String msg = ex.getMessage();
        if (msg == null || msg.isBlank()) {
            msg = ex.getClass().getSimpleName();
        }
        final int max = 250;
        if (msg.length() > max) {
            return msg.substring(0, max - 3) + "...";
        }
        return msg;
    }

    private void handleCancellation(UUID jobId) {
        SelectiveRetrievalJob job = jobRepository.findById(jobId).orElseThrow();
        try {
            openSearchClient.indices().delete(d -> d.index(job.getRestoreIndex()));
            job.setStatus(RetrievalJobStatus.CANCELLED);
        } catch (Exception ex) {
            job.setStatus(RetrievalJobStatus.DELETE_FAILED);
            job.setDeleteErrorMessage(summarizeError(ex));
            job.setDeleteAttemptedAt(Instant.now());
            job.setRetryCount(job.getRetryCount() + 1);
        }
        job.setCompletedAt(Instant.now());
        jobRepository.save(job);
    }
}

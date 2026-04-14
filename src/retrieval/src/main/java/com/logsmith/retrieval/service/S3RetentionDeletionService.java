package com.logsmith.retrieval.service;

import com.logsmith.retrieval.config.RetrievalProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.util.ArrayList;
import java.util.List;
//https://www.youtube.com/watch?v=MPUN9TCijIM
@Slf4j
@Component
@RequiredArgsConstructor
public class S3RetentionDeletionService {

    private final S3Client s3Client;
    private final RetrievalProperties properties;

    public DeletionResult deleteWithRetry(List<String> keys) {
        if (keys.isEmpty()) {
            return new DeletionResult(0, 0, List.of());
        }

        int batchSize = Math.max(1, properties.retentionCleanup().deleteBatchSize());
        int maxRetries = Math.max(0, properties.retentionCleanup().maxRetries());
        long backoffBaseMs = Math.max(50L, properties.retentionCleanup().backoffBaseMs());
        long backoffMaxMs = Math.max(backoffBaseMs, properties.retentionCleanup().backoffMaxMs());

        long deleted = 0;
        long failed = 0;
        List<String> errors = new ArrayList<>();
        for (int i = 0; i < keys.size(); i += batchSize) {
            List<String> batch = keys.subList(i, Math.min(i + batchSize, keys.size()));
            boolean ok = false;
            for (int attempt = 0; attempt <= maxRetries; attempt++) {
                try {
                    deleteBatch(batch);
                    deleted += batch.size();
                    ok = true;
                    break;
                } catch (S3Exception ex) {
                    if (!isTransient(ex) || attempt == maxRetries) {
                        failed += batch.size();
                        errors.add(ex.awsErrorDetails() != null ? ex.awsErrorDetails().errorMessage() : ex.getMessage());
                        break;
                    }
                    sleep(backoff(attempt, backoffBaseMs, backoffMaxMs));
                } catch (Exception ex) {
                    if (attempt == maxRetries) {
                        failed += batch.size();
                        errors.add(ex.getMessage());
                        break;
                    }
                    sleep(backoff(attempt, backoffBaseMs, backoffMaxMs));
                }
            }
            if (!ok) {
                log.warn("Cold retention delete batch failed for {} objects", batch.size());
            }
        }
        return new DeletionResult(deleted, failed, errors);
    }

    private void deleteBatch(List<String> keys) {
        List<ObjectIdentifier> objects = keys.stream()
                .map(k -> ObjectIdentifier.builder().key(k).build())
                .toList();
        DeleteObjectsRequest request = DeleteObjectsRequest.builder()
                .bucket(properties.s3().bucket())
                .delete(Delete.builder().objects(objects).quiet(true).build())
                .build();
        s3Client.deleteObjects(request);
    }

    static boolean isTransient(S3Exception ex) {
        int code = ex.statusCode();
        return code == 429 || code >= 500;
    }

    private static long backoff(int attempt, long base, long max) {
        long value = base * (1L << Math.min(attempt, 10));
        return Math.min(value, max);
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
        }
    }

    public record DeletionResult(
            long deletedCount,
            long failedCount,
            List<String> errors
    ) {
    }
}

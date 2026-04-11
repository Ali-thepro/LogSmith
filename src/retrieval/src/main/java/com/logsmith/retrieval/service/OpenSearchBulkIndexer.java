package com.logsmith.retrieval.service;

import lombok.RequiredArgsConstructor;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch._types.ErrorCause;
import org.opensearch.client.opensearch.core.BulkResponse;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class OpenSearchBulkIndexer {

    private final OpenSearchClient openSearchClient;

    public void bulkIndex(String indexName, List<IndexDocument> docs, int maxRetries) throws Exception {
        if (docs.isEmpty()) {
            return;
        }
        int attempt = 0;
        while (true) {
            try {
                BulkResponse response = openSearchClient.bulk(b -> {
                    for (IndexDocument doc : docs) {
                        b.operations(op -> op.index(i -> i
                                .index(indexName)
                                .id(doc.id())
                                .document(doc.source())));
                    }
                    return b;
                });

                if (!response.errors()) {
                    return;
                }

                boolean retryable = false;
                for (var item : response.items()) {
                    ErrorCause error = item.error();
                    if (error != null && (item.status() == 429 || item.status() >= 500)) {
                        retryable = true;
                    } else if (error != null) {
                        throw new IllegalStateException("Non-retryable bulk item failure: " + error.reason());
                    }
                }

                if (!retryable || attempt >= maxRetries) {
                    throw new IllegalStateException("Bulk indexing failed after retries");
                }
            } catch (Exception ex) {
                if (attempt >= maxRetries) {
                    throw ex;
                }
            }

            attempt++;
            long backoffMillis = Math.min(30_000L, 1000L * (1L << Math.min(attempt, 6)));
            Thread.sleep(backoffMillis);
        }
    }

    public record IndexDocument(String id, Map<String, Object> source) {
    }
}

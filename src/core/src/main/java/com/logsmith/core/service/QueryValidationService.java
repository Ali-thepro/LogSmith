package com.logsmith.core.service;

import com.logsmith.core.dto.QueryValidationResponse;
import lombok.extern.slf4j.Slf4j;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch.indices.ValidateQueryResponse;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class QueryValidationService {

    private final OpenSearchClient openSearchClient;

    public QueryValidationService(OpenSearchClient openSearchClient) {
        this.openSearchClient = openSearchClient;
    }

    public QueryValidationResponse validate(String query) {
        try {
            ValidateQueryResponse response = openSearchClient
                    .indices()
                    .validateQuery(r -> r
                            .query(q -> q.queryString(qs -> qs
                                    .query(query)
                                    .defaultField("message")
                                    .lenient(false)
                            ))
                            .explain(true)
                    );

            if (response.valid()) {
                return new QueryValidationResponse(true, null);
            }

            String error = extractError(response);
            return new QueryValidationResponse(false, error);

        } catch (Exception e) {
            log.debug("OpenSearch validation unavailable, returning valid=true: {}", e.getMessage());
            return new QueryValidationResponse(true, null);
        }
    }

    private String extractError(ValidateQueryResponse response) {
        if (response.explanations() == null || response.explanations().isEmpty()) {
            return "Invalid query syntax";
        }
        String raw = response.explanations().get(0).error();
        if (raw == null) {
            return "Invalid query syntax";
        }
        return raw
                .replaceAll("^.*?Exception\\[", "")
                .replaceAll("\\]\\s*$", "");
    }
}

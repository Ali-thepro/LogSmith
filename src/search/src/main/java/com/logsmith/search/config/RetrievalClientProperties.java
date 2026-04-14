package com.logsmith.search.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "logsmith.retrieval")
public record RetrievalClientProperties(
        String baseUrl
) {
    public RetrievalClientProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "http://localhost:8087";
        }
    }
}

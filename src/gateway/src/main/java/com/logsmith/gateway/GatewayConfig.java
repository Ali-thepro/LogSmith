package com.logsmith.gateway;

import com.logsmith.gateway.filter.IngestionKeyValidationFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    private final String coreServiceUrl;
    private final String ingestServiceUrl;
    private final String searchServiceUrl;
    private final String retrievalServiceUrl;
    private final IngestionKeyValidationFilter ingestionKeyValidationFilter;

    public GatewayConfig(
            @Value("${logsmith.core.url}") String coreServiceUrl,
            @Value("${logsmith.ingest.url}") String ingestServiceUrl,
            @Value("${logsmith.search.url}") String searchServiceUrl,
            @Value("${logsmith.retrieval.url}") String retrievalServiceUrl,
            IngestionKeyValidationFilter ingestionKeyValidationFilter) {
        this.coreServiceUrl = coreServiceUrl;
        this.ingestServiceUrl = ingestServiceUrl;
        this.searchServiceUrl = searchServiceUrl;
        this.retrievalServiceUrl = retrievalServiceUrl;
        this.ingestionKeyValidationFilter = ingestionKeyValidationFilter;
    }

    @Bean
    public RouteLocator routeLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("core", r -> r
                        .path("/api/users/**", "/api/auth/**", "/api/tenants/**",
                              "/api/parser-profiles/**", "/api/services/**", "/api/ingestion-keys/**",
                              "/api/roles/**", "/api/alert-rules/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri(coreServiceUrl))
                .route("core-internal", r -> r
                        .path("/api/internal/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri(coreServiceUrl))
                .route("live-tail", r -> r
                        .path("/api/search/live-tail/**")
                        .filters(f -> f.stripPrefix(1))
                        .metadata("response-timeout", -1)
                        .metadata("connect-timeout", 5000)
                        .uri(searchServiceUrl))
                .route("search", r -> r
                        .path("/api/search/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri(searchServiceUrl))
                .route("retrieval", r -> r
                        .path("/api/selective-retrieval/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri(retrievalServiceUrl))
                .route("ingest", r -> r
                        .path("/ingest")
                        .filters(f -> f.filter(ingestionKeyValidationFilter.apply(new IngestionKeyValidationFilter.Config())))
                        .uri(ingestServiceUrl))
                .build();
    }
}

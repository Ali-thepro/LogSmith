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
    private final IngestionKeyValidationFilter ingestionKeyValidationFilter;

    public GatewayConfig(
            @Value("${logsmith.core.url}") String coreServiceUrl,
            @Value("${logsmith.ingest.url}") String ingestServiceUrl,
            IngestionKeyValidationFilter ingestionKeyValidationFilter) {
        this.coreServiceUrl = coreServiceUrl;
        this.ingestServiceUrl = ingestServiceUrl;
        this.ingestionKeyValidationFilter = ingestionKeyValidationFilter;
    }

    @Bean
    public RouteLocator routeLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("core", r -> r
                        .path("/api/users/**", "/api/auth/**", "/api/tenants/**",
                              "/api/parser-profiles/**", "/api/services/**", "/api/ingestion-keys/**",
                              "/api/roles/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri(coreServiceUrl))
                .route("core-internal", r -> r
                        .path("/api/internal/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri(coreServiceUrl))
                .route("ingest", r -> r
                        .path("/ingest")
                        .filters(f -> f.filter(ingestionKeyValidationFilter.apply(new IngestionKeyValidationFilter.Config())))
                        .uri(ingestServiceUrl))
                .build();
    }
}

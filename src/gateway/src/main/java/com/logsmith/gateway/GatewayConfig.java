package com.logsmith.gateway;

import com.logsmith.gateway.filter.IngestionKeyValidationFilter;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    private static final String CORE_SERVICE = "http://localhost:8081";
    private static final String INGEST_SERVICE = "http://localhost:8082";

    private final IngestionKeyValidationFilter ingestionKeyValidationFilter;

    public GatewayConfig(IngestionKeyValidationFilter ingestionKeyValidationFilter) {
        this.ingestionKeyValidationFilter = ingestionKeyValidationFilter;
    }

    @Bean
    public RouteLocator routeLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("core", r -> r
                        .path("/api/users/**", "/api/auth/**", "/api/tenants/**", "/api/parser-profiles/**", "/api/services/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri(CORE_SERVICE))
                .route("core-internal", r -> r
                        .path("/api/internal/**")
                        .filters(f -> f.stripPrefix(1))
                        .uri(CORE_SERVICE))
                .route("ingest", r -> r
                        .path("/ingest")
                        .filters(f -> f.filter(ingestionKeyValidationFilter.apply(new IngestionKeyValidationFilter.Config())))
                        .uri(INGEST_SERVICE))
                .build();
    }
}

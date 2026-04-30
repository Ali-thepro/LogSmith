package com.logsmith.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NullMarked;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Slf4j
@Component
public class IngestionKeyValidationFilter extends AbstractGatewayFilterFactory<IngestionKeyValidationFilter.Config> {

    private static final String X_INGESTION_KEY_HEADER = "X-INGESTION-KEY";
    private static final String VALIDATED_TENANT_ID_HEADER = "X-TENANT-ID";
    private static final String VALIDATED_SERVICE_ID_HEADER = "X-SERVICE-ID";
    private static final String VALIDATED_PARSER_PROFILE_ID_HEADER = "X-PARSER-PROFILE-ID";

    private final WebClient webClient;

    public IngestionKeyValidationFilter(@Value("${logsmith.core.url}") String coreBaseUrl) {
        super(Config.class);
        this.webClient = WebClient.builder()
                .baseUrl(coreBaseUrl)
                .build();
    }

    @Override
    @NullMarked
    public GatewayFilter apply(Config config) {
        return (exchange, chain) -> {
            ServerHttpRequest request = exchange.getRequest();

            String ingestionKey = request.getHeaders().getFirst(X_INGESTION_KEY_HEADER);

            if (ingestionKey == null || ingestionKey.isBlank()) {
                return unauthorized(exchange, "Missing or empty X-INGESTION-KEY header");
            }

            // IMPORTANT: switchIfEmpty and onErrorResume must only cover validateKey(),
            // NOT chain.filter(). chain.filter() returns Mono<Void> which never emits
            // an element, so switchIfEmpty would always fire if placed after flatMap.
            return validateKey(ingestionKey)
                    .switchIfEmpty(Mono.defer(() ->
                            unauthorized(exchange, "Invalid or inactive ingestion key")
                                    .then(Mono.<ValidationResult>empty())))
                    .onErrorResume(e -> {
                        log.error("Error validating ingestion key", e);
                        return unauthorized(exchange, "Ingestion key validation failed")
                                .then(Mono.<ValidationResult>empty());
                    })
                    .flatMap(validationResult -> {
                        var requestBuilder = request.mutate()
                                .header(VALIDATED_TENANT_ID_HEADER, validationResult.tenantId().toString())
                                .header(VALIDATED_SERVICE_ID_HEADER, validationResult.serviceId().toString());
                        if (validationResult.parserProfileId() != null) {
                            requestBuilder.header(VALIDATED_PARSER_PROFILE_ID_HEADER, validationResult.parserProfileId().toString());
                        }
                        ServerHttpRequest modifiedRequest = requestBuilder.build();
                        log.debug("Validated ingestion key for tenant ID: {}, service ID: {}, parser profile ID: {}",
                                validationResult.tenantId(), validationResult.serviceId(), validationResult.parserProfileId());
                        return chain.filter(exchange.mutate().request(modifiedRequest).build());
                    });
        };
    }

    private Mono<ValidationResult> validateKey(String ingestionKey) {
        String uri = "/internal/ingestion-keys/validate";
        log.debug("Calling core service at: {}", uri);
        return webClient.get()
                .uri(uri)
                .header(X_INGESTION_KEY_HEADER, ingestionKey)
                .exchangeToMono(response -> {
                    if (response.statusCode().is2xxSuccessful()) {
                        return response.bodyToMono(CoreValidationResponse.class)
                                .map(resp -> new ValidationResult(resp.tenantId(), resp.serviceId(), resp.parserProfileId()));
                    }
                    return response.bodyToMono(String.class)
                            .defaultIfEmpty("")
                            .flatMap(body -> {
                                log.warn("Ingestion key validation failed: status={}, body={}", response.statusCode(), body);
                                return Mono.error(new RuntimeException("Validation failed: " + response.statusCode() + (body.isBlank() ? "" : " " + body)));
                            });
                });
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().add(HttpHeaders.CONTENT_TYPE, "text/plain");
        return response.writeWith(Mono.just(response.bufferFactory().wrap(message.getBytes())));
    }

    public static class Config {
        // SCG requires a config class in file
    }

    /** Matches core service GET /internal/ingestion-keys/validate response body. */
    private record CoreValidationResponse(UUID tenantId, UUID serviceId, UUID parserProfileId) {}

    private record ValidationResult(UUID tenantId, UUID serviceId, UUID parserProfileId) {}
}

package com.logsmith.normaliser.client;

import com.logsmith.parser.dto.ParserProfileDto;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.UUID;

@Slf4j
@Component
public class ParserProfileClient {

    private final RestClient restClient;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;

    public ParserProfileClient(
            @Value("${logsmith.core.url}") String coreUrl,
            @Value("${logsmith.internal.secret:dev-internal-secret}") String internalSecret,
            CircuitBreakerRegistry cbRegistry,
            RetryRegistry retryRegistry) {
        this.restClient = RestClient.builder()
                .baseUrl(coreUrl)
                .defaultHeader("X-Internal-Secret", internalSecret)
                .build();
        this.circuitBreaker = cbRegistry.circuitBreaker("core-profile-client");
        this.retry = retryRegistry.retry("core-profile-client");
    }

    public ParserProfileDto getProfile(UUID profileId) {
        try {
            return Retry.decorateCheckedSupplier(retry,
                CircuitBreaker.decorateCheckedSupplier(circuitBreaker, () ->
                    restClient.get()
                        .uri("/internal/parser-profiles/{id}", profileId)
                        .retrieve()
                        .body(ParserProfileDto.class)
                )
            ).get();
        } catch (Throwable t) {
            if (t instanceof RuntimeException re) {
                throw re;
            }
            throw new RuntimeException("Failed to fetch parser profile: " + profileId, t);
        }
    }
}

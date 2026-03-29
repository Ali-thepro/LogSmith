package com.logsmith.search.exception;

import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.ratelimiter.RequestNotPermitted;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

@DisplayName("SearchExceptionHandler Tests")
class SearchExceptionHandlerTest {

    private final SearchExceptionHandler handler = new SearchExceptionHandler();

    @Test
    @DisplayName("should return 429 for rate limit exceeded")
    void shouldReturn429ForRateLimit() {
        RequestNotPermitted ex = mock(RequestNotPermitted.class);
        ResponseEntity<Map<String, Object>> response = handler.handleRateLimit(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(response.getHeaders().getFirst("Retry-After")).isEqualTo("1");
        assertThat(response.getBody()).containsEntry("error", "Rate limit exceeded");
    }

    @Test
    @DisplayName("should return 503 for circuit breaker open")
    void shouldReturn503ForCircuitOpen() {
        CallNotPermittedException ex = mock(CallNotPermittedException.class);
        ResponseEntity<Map<String, Object>> response = handler.handleCircuitOpen(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).containsEntry("error", "Search temporarily unavailable");
    }

    @Test
    @DisplayName("should return 503 for bulkhead full")
    void shouldReturn503ForBulkheadFull() {
        BulkheadFullException ex = mock(BulkheadFullException.class);
        ResponseEntity<Map<String, Object>> response = handler.handleBulkheadFull(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).containsEntry("error", "Too many concurrent requests");
    }

    @Test
    @DisplayName("should return 503 for service unavailable")
    void shouldReturn503ForServiceUnavailable() {
        ServiceUnavailableException ex = new ServiceUnavailableException("Backend down");
        ResponseEntity<Map<String, Object>> response = handler.handleServiceUnavailable(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody()).containsEntry("error", "Backend down");
    }

    @Test
    @DisplayName("should return 400 for invalid query")
    void shouldReturn400ForInvalidQuery() {
        InvalidQueryException ex = new InvalidQueryException("Bad syntax");
        ResponseEntity<Map<String, Object>> response = handler.handleInvalidQuery(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsEntry("error", "Invalid query");
        assertThat(response.getBody()).containsEntry("details", "Bad syntax");
    }

    @Test
    @DisplayName("should return 400 for constraint violation")
    void shouldReturn400ForConstraintViolation() {
        ConstraintViolationException ex = new ConstraintViolationException("validation failed", Set.of());
        ResponseEntity<Map<String, Object>> response = handler.handleConstraintViolation(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsEntry("error", "Validation failed");
    }

    @Test
    @DisplayName("should return 403 for access denied")
    void shouldReturn403ForAccessDenied() {
        AccessDeniedException ex = new AccessDeniedException("No permission");
        ResponseEntity<Map<String, Object>> response = handler.handleAccessDenied(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).containsEntry("error", "Insufficient permissions");
    }

    @Test
    @DisplayName("should return 500 for generic exception")
    void shouldReturn500ForGenericException() {
        Exception ex = new RuntimeException("Unexpected");
        ResponseEntity<Map<String, Object>> response = handler.handleGeneric(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).containsEntry("error", "Internal error");
        assertThat(response.getBody()).doesNotContainKey("details");
    }

    @Test
    @DisplayName("should not include details when null")
    void shouldNotIncludeNullDetails() {
        ServiceUnavailableException ex = new ServiceUnavailableException("Down");
        ResponseEntity<Map<String, Object>> response = handler.handleServiceUnavailable(ex);

        assertThat(response.getBody()).doesNotContainKey("details");
    }
}

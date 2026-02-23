package com.logsmith.core.unit.exception;

import com.logsmith.core.dto.response.ErrorResponse;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("GlobalExceptionHandler Tests")
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest();
        request.setRequestURI("/api/test");
    }

    @Nested
    @DisplayName("handleApiException()")
    class HandleApiExceptionTests {

        @Test
        @DisplayName("should handle USER_NOT_FOUND")
        void handleApiException_UserNotFound() {
            // Given
            ApiException ex = new ApiException(ErrorCode.USER_NOT_FOUND);

            // When
            ResponseEntity<ErrorResponse> response = handler.handleApiException(ex, request);

            // Then
            assertThat(response.getStatusCode().value()).isEqualTo(404);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getCode()).isEqualTo("USER_NOT_FOUND");
            assertThat(response.getBody().getPath()).isEqualTo("/api/test");
        }

        @Test
        @DisplayName("should handle TENANT_NOT_FOUND")
        void handleApiException_TenantNotFound() {
            // Given
            ApiException ex = new ApiException(ErrorCode.TENANT_NOT_FOUND);

            // When
            ResponseEntity<ErrorResponse> response = handler.handleApiException(ex, request);

            // Then
            assertThat(response.getStatusCode().value()).isEqualTo(404);
            assertThat(response.getBody().getCode()).isEqualTo("TENANT_NOT_FOUND");
        }

        @Test
        @DisplayName("should handle USER_EXISTS")
        void handleApiException_UserExists() {
            // Given
            ApiException ex = new ApiException(ErrorCode.USER_EXISTS, "User already exists");

            // When
            ResponseEntity<ErrorResponse> response = handler.handleApiException(ex, request);

            // Then
            assertThat(response.getStatusCode().value()).isEqualTo(409);
            assertThat(response.getBody().getCode()).isEqualTo("USER_EXISTS");
            assertThat(response.getBody().getMessage()).isEqualTo("User already exists");
        }

        @Test
        @DisplayName("should handle TENANT_EXISTS")
        void handleApiException_TenantExists() {
            // Given
            ApiException ex = new ApiException(ErrorCode.TENANT_EXISTS, "Tenant already exists");

            // When
            ResponseEntity<ErrorResponse> response = handler.handleApiException(ex, request);

            // Then
            assertThat(response.getStatusCode().value()).isEqualTo(409);
            assertThat(response.getBody().getCode()).isEqualTo("TENANT_EXISTS");
        }

        @Test
        @DisplayName("should handle FORBIDDEN")
        void handleApiException_Forbidden() {
            // Given
            ApiException ex = new ApiException(ErrorCode.FORBIDDEN);

            // When
            ResponseEntity<ErrorResponse> response = handler.handleApiException(ex, request);

            // Then
            assertThat(response.getStatusCode().value()).isEqualTo(403);
            assertThat(response.getBody().getCode()).isEqualTo("FORBIDDEN");
        }

        @Test
        @DisplayName("should handle UNAUTHORIZED")
        void handleApiException_Unauthorized() {
            // Given
            ApiException ex = new ApiException(ErrorCode.UNAUTHORIZED);

            // When
            ResponseEntity<ErrorResponse> response = handler.handleApiException(ex, request);

            // Then
            assertThat(response.getStatusCode().value()).isEqualTo(401);
            assertThat(response.getBody().getCode()).isEqualTo("UNAUTHORIZED");
        }

        @Test
        @DisplayName("should handle KEYCLOAK_ERROR")
        void handleApiException_KeycloakError() {
            // Given
            ApiException ex = new ApiException(ErrorCode.KEYCLOAK_ERROR, "Keycloak unavailable");

            // When
            ResponseEntity<ErrorResponse> response = handler.handleApiException(ex, request);

            // Then
            assertThat(response.getStatusCode().value()).isEqualTo(503);
            assertThat(response.getBody().getCode()).isEqualTo("KEYCLOAK_ERROR");
        }
        @Test
        @DisplayName("should handle SERVICE_NOT_FOUND")
        void handleApiException_ServiceNotFound() {
            ApiException ex = new ApiException(ErrorCode.SERVICE_NOT_FOUND);
            ResponseEntity<ErrorResponse> response = handler.handleApiException(ex, request);
            assertThat(response.getStatusCode().value()).isEqualTo(404);
            assertThat(response.getBody().getCode()).isEqualTo("SERVICE_NOT_FOUND");
        }

        @Test
        @DisplayName("should handle SERVICE_EXISTS")
        void handleApiException_ServiceExists() {
            ApiException ex = new ApiException(ErrorCode.SERVICE_EXISTS);
            ResponseEntity<ErrorResponse> response = handler.handleApiException(ex, request);
            assertThat(response.getStatusCode().value()).isEqualTo(409);
            assertThat(response.getBody().getCode()).isEqualTo("SERVICE_EXISTS");
        }

        @Test
        @DisplayName("should handle INGESTION_KEY_NOT_FOUND")
        void handleApiException_IngestionKeyNotFound() {
            ApiException ex = new ApiException(ErrorCode.INGESTION_KEY_NOT_FOUND);
            ResponseEntity<ErrorResponse> response = handler.handleApiException(ex, request);
            assertThat(response.getStatusCode().value()).isEqualTo(404);
            assertThat(response.getBody().getCode()).isEqualTo("INGESTION_KEY_NOT_FOUND");
        }

        @Test
        @DisplayName("should handle PARSER_PROFILE_NOT_FOUND")
        void handleApiException_ParserProfileNotFound() {
            ApiException ex = new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND);
            ResponseEntity<ErrorResponse> response = handler.handleApiException(ex, request);
            assertThat(response.getStatusCode().value()).isEqualTo(404);
            assertThat(response.getBody().getCode()).isEqualTo("PARSER_PROFILE_NOT_FOUND");
        }

        @Test
        @DisplayName("should handle PARSER_PROFILE_EXISTS")
        void handleApiException_ParserProfileExists() {
            ApiException ex = new ApiException(ErrorCode.PARSER_PROFILE_EXISTS);
            ResponseEntity<ErrorResponse> response = handler.handleApiException(ex, request);
            assertThat(response.getStatusCode().value()).isEqualTo(409);
            assertThat(response.getBody().getCode()).isEqualTo("PARSER_PROFILE_EXISTS");
        }
    }

    @Nested
    @DisplayName("handleHttpMessageNotReadable()")
    class HandleHttpMessageNotReadableTests {

        @Test
        @DisplayName("should handle HttpMessageNotReadableException with 400")
        void handleHttpMessageNotReadable_Returns400() {
            // Given
            HttpMessageNotReadableException ex = mock(HttpMessageNotReadableException.class);
            when(ex.getMessage()).thenReturn("Invalid request body");

            // When
            ResponseEntity<ErrorResponse> response = handler.handleHttpMessageNotReadable(ex, request);

            // Then
            assertThat(response.getStatusCode().value()).isEqualTo(400);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getCode()).isEqualTo("VALIDATION_ERROR");
            assertThat(response.getBody().getMessage()).isEqualTo("Invalid request body");
            assertThat(response.getBody().getPath()).isEqualTo("/api/test");
        }
    }

    @Nested
    @DisplayName("handleValidation()")
    class HandleValidationTests {

        @Test
        @DisplayName("should handle validation errors with field details")
        void handleValidation_WithFieldErrors() {
            // Given
            MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
            BindingResult bindingResult = mock(BindingResult.class);

            List<FieldError> fieldErrors = List.of(
                    new FieldError("request", "email", "Email is required"),
                    new FieldError("request", "password", "Password is required")
            );

            when(ex.getBindingResult()).thenReturn(bindingResult);
            when(bindingResult.getFieldErrors()).thenReturn(fieldErrors);

            // When
            ResponseEntity<ErrorResponse> response = handler.handleValidation(ex, request);

            // Then
            assertThat(response.getStatusCode().value()).isEqualTo(400);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getCode()).isEqualTo("VALIDATION_ERROR");
            assertThat(response.getBody().getMessage()).isEqualTo("Validation failed");
            assertThat(response.getBody().getErrors()).containsEntry("email", "Email is required");
            assertThat(response.getBody().getErrors()).containsEntry("password", "Password is required");
        }

        @Test
        @DisplayName("should handle validation with empty field errors")
        void handleValidation_EmptyFieldErrors() {
            // Given
            MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
            BindingResult bindingResult = mock(BindingResult.class);

            when(ex.getBindingResult()).thenReturn(bindingResult);
            when(bindingResult.getFieldErrors()).thenReturn(List.of());

            // When
            ResponseEntity<ErrorResponse> response = handler.handleValidation(ex, request);

            // Then
            assertThat(response.getStatusCode().value()).isEqualTo(400);
            assertThat(response.getBody().getErrors()).isEmpty();
        }
    }

    @Nested
    @DisplayName("handleAuth()")
    class HandleAuthTests {

        @Test
        @DisplayName("should handle authentication exception")
        void handleAuth_Returns401() {
            // Given
            BadCredentialsException ex = new BadCredentialsException("Invalid credentials");

            // When
            ResponseEntity<ErrorResponse> response = handler.handleAuth(ex, request);

            // Then
            assertThat(response.getStatusCode().value()).isEqualTo(401);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getCode()).isEqualTo("UNAUTHORIZED");
            assertThat(response.getBody().getMessage()).isEqualTo("Unauthorized");
        }
    }

    @Nested
    @DisplayName("handleAccessDenied()")
    class HandleAccessDeniedTests {

        @Test
        @DisplayName("should handle access denied exception")
        void handleAccessDenied_Returns403() {
            // Given
            AccessDeniedException ex = new AccessDeniedException("Access denied");

            // When
            ResponseEntity<ErrorResponse> response = handler.handleAccessDenied(ex, request);

            // Then
            assertThat(response.getStatusCode().value()).isEqualTo(403);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getCode()).isEqualTo("FORBIDDEN");
            assertThat(response.getBody().getMessage()).isEqualTo("Access denied");
        }
    }

    @Nested
    @DisplayName("handleGeneral()")
    class HandleGeneralTests {

        @Test
        @DisplayName("should handle unexpected exception")
        void handleGeneral_Returns500() {
            // Given
            Exception ex = new RuntimeException("Unexpected error");

            // When
            ResponseEntity<ErrorResponse> response = handler.handleGeneral(ex, request);

            // Then
            assertThat(response.getStatusCode().value()).isEqualTo(500);
            assertThat(response.getBody()).isNotNull();
            assertThat(response.getBody().getCode()).isEqualTo("INTERNAL_ERROR");
            assertThat(response.getBody().getMessage()).isEqualTo("Internal server error");
        }

        @Test
        @DisplayName("should handle null pointer exception")
        void handleGeneral_NullPointer_Returns500() {
            // Given
            NullPointerException ex = new NullPointerException();

            // When
            ResponseEntity<ErrorResponse> response = handler.handleGeneral(ex, request);

            // Then
            assertThat(response.getStatusCode().value()).isEqualTo(500);
            assertThat(response.getBody().getCode()).isEqualTo("INTERNAL_ERROR");
        }
    }
}

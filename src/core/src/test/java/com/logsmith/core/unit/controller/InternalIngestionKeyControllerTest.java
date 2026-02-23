package com.logsmith.core.unit.controller;

import com.logsmith.core.config.SecurityConfig;
import com.logsmith.core.controller.internal.InternalIngestionKeyController;
import com.logsmith.core.dto.response.IngestionKeyValidationResponse;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.exception.GlobalExceptionHandler;
import com.logsmith.core.service.IngestionKeyService;
import com.logsmith.core.unit.base.BaseControllerTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InternalIngestionKeyController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("InternalIngestionKeyController Tests")
class InternalIngestionKeyControllerTest extends BaseControllerTest {

    private static final String INGESTION_KEY_HEADER = "X-INGESTION-KEY";

    @MockitoBean
    private IngestionKeyService ingestionKeyService;

    @Nested
    @DisplayName("GET /internal/ingestion-keys/validate")
    class ValidateKeyTests {

        @Test
        @DisplayName("should validate key and return tenant, service, and parser profile ids")
        void validateKey_Success_Returns200() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            UUID serviceId = UUID.randomUUID();
            UUID parserProfileId = UUID.randomUUID();
            String plainKey = "lsk_abc123def456abc123def456abc123def456abc123def456abc123def456abc1";

            IngestionKeyValidationResponse response = IngestionKeyValidationResponse.builder()
                    .tenantId(tenantId)
                    .serviceId(serviceId)
                    .parserProfileId(parserProfileId)
                    .build();

            when(ingestionKeyService.validateKey(plainKey)).thenReturn(response);

            // When/Then
            mockMvc.perform(get("/internal/ingestion-keys/validate")
                            .header(INGESTION_KEY_HEADER, plainKey))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tenantId").value(tenantId.toString()))
                    .andExpect(jsonPath("$.serviceId").value(serviceId.toString()))
                    .andExpect(jsonPath("$.parserProfileId").value(parserProfileId.toString()));
        }

        @Test
        @DisplayName("should return 200 with null parserProfileId when no profile is associated")
        void validateKey_WithoutParserProfile_Returns200() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            UUID serviceId = UUID.randomUUID();
            String plainKey = "lsk_abc123def456abc123def456abc123def456abc123def456abc123def456abc1";

            IngestionKeyValidationResponse response = IngestionKeyValidationResponse.builder()
                    .tenantId(tenantId)
                    .serviceId(serviceId)
                    .parserProfileId(null)
                    .build();

            when(ingestionKeyService.validateKey(plainKey)).thenReturn(response);

            // When/Then
            mockMvc.perform(get("/internal/ingestion-keys/validate")
                            .header(INGESTION_KEY_HEADER, plainKey))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tenantId").value(tenantId.toString()))
                    .andExpect(jsonPath("$.serviceId").value(serviceId.toString()))
                    .andExpect(jsonPath("$.parserProfileId").doesNotExist());
        }

        @Test
        @DisplayName("should return 401 when the key is invalid or does not match any stored hash")
        void validateKey_InvalidKey_Returns401() throws Exception {
            // Given
            String invalidKey = "lsk_invalid_key_value_that_has_no_match";

            when(ingestionKeyService.validateKey(anyString()))
                    .thenThrow(new ApiException(ErrorCode.UNAUTHORIZED, "Invalid ingestion key"));

            // When/Then
            mockMvc.perform(get("/internal/ingestion-keys/validate")
                            .header(INGESTION_KEY_HEADER, invalidKey))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }

        @Test
        @DisplayName("should return 401 when the key header contains a blank value")
        void validateKey_BlankKey_Returns401() throws Exception {
            // Given
            when(ingestionKeyService.validateKey(anyString()))
                    .thenThrow(new ApiException(ErrorCode.UNAUTHORIZED, "Ingestion key is required"));

            // When/Then
            mockMvc.perform(get("/internal/ingestion-keys/validate")
                            .header(INGESTION_KEY_HEADER, "   "))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        }
    }
}

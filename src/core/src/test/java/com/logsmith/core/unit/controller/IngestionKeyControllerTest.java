package com.logsmith.core.unit.controller;

import com.logsmith.core.config.SecurityConfig;
import com.logsmith.core.controller.IngestionKeyController;
import com.logsmith.core.dto.request.IngestionKeyRequest;
import com.logsmith.core.dto.response.IngestionKeyResponse;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.exception.GlobalExceptionHandler;
import com.logsmith.core.service.IngestionKeyService;
import com.logsmith.core.unit.base.BaseControllerTest;
import com.logsmith.core.util.TestDataFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(IngestionKeyController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("IngestionKeyController Tests")
class IngestionKeyControllerTest extends BaseControllerTest {

    @MockitoBean
    private IngestionKeyService ingestionKeyService;

    @Nested
    @DisplayName("POST /ingestion-keys")
    class CreateKeyTests {

        @Test
        @DisplayName("should create ingestion key and return 201")
        void createKey_Success_Returns201() throws Exception {
            // Given
            UUID logServiceId = UUID.randomUUID();
            IngestionKeyRequest request = TestDataFactory.createIngestionKeyRequest("My Key", logServiceId);
            IngestionKeyResponse response = IngestionKeyResponse.builder()
                    .id(UUID.randomUUID())
                    .name(request.getName())
                    .key("lsk_abc123def456abc123def456abc123def456abc123def456abc123def456abc1")
                    .keyPrefix("lsk_abc1")
                    .serviceId(logServiceId)
                    .build();

            when(ingestionKeyService.createIngestionKey(any(IngestionKeyRequest.class))).thenReturn(response);

            // When/Then
            mockMvc.perform(post("/ingestion-keys")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").exists())
                    .andExpect(jsonPath("$.name").value(request.getName()))
                    .andExpect(jsonPath("$.key").exists())
                    .andExpect(jsonPath("$.keyPrefix").value("lsk_abc1"))
                    .andExpect(jsonPath("$.serviceId").value(logServiceId.toString()));
        }

        @Test
        @DisplayName("should return 400 for missing name")
        void createKey_MissingName_Returns400() throws Exception {
            // Given
            IngestionKeyRequest request = IngestionKeyRequest.builder()
                    .name(null)
                    .serviceId(UUID.randomUUID())
                    .build();

            // When/Then
            mockMvc.perform(post("/ingestion-keys")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors.name").exists());
        }

        @Test
        @DisplayName("should return 400 for missing logServiceId")
        void createKey_MissingLogServiceId_Returns400() throws Exception {
            // Given
            IngestionKeyRequest request = IngestionKeyRequest.builder()
                    .name("My Key")
                    .serviceId(null)
                    .build();

            // When/Then
            mockMvc.perform(post("/ingestion-keys")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors.serviceId").exists());
        }

        @Test
        @DisplayName("should return 404 when referenced log service does not exist")
        void createKey_ServiceNotFound_Returns404() throws Exception {
            // Given
            IngestionKeyRequest request = TestDataFactory.createIngestionKeyRequest();

            when(ingestionKeyService.createIngestionKey(any(IngestionKeyRequest.class)))
                    .thenThrow(new ApiException(ErrorCode.SERVICE_NOT_FOUND));

            // When/Then
            mockMvc.perform(post("/ingestion-keys")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("SERVICE_NOT_FOUND"));
        }

        @Test
        @DisplayName("should return 400 for invalid JSON body")
        void createKey_InvalidJson_Returns400() throws Exception {
            // Given
            String invalidJson = "not valid json";

            // When/Then
            mockMvc.perform(post("/ingestion-keys")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidJson))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
    }

    @Nested
    @DisplayName("GET /ingestion-keys/service/{serviceId}")
    class GetKeysTests {

        @Test
        @DisplayName("should return list of ingestion keys")
        void getKeys_Success_Returns200() throws Exception {
            // Given
            UUID logServiceId = UUID.randomUUID();
            List<IngestionKeyResponse> keys = List.of(
                    IngestionKeyResponse.builder()
                            .id(UUID.randomUUID()).name("Key A").key(null)
                            .keyPrefix("lsk_aaa1").serviceId(logServiceId).build(),
                    IngestionKeyResponse.builder()
                            .id(UUID.randomUUID()).name("Key B").key(null)
                            .keyPrefix("lsk_bbb2").serviceId(logServiceId).build()
            );

            when(ingestionKeyService.getKeysForCurrentTenant(logServiceId)).thenReturn(keys);

            // When/Then
            mockMvc.perform(get("/ingestion-keys/service/{serviceId}", logServiceId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$[0].name").value("Key A"))
                    .andExpect(jsonPath("$[0].key").doesNotExist())
                    .andExpect(jsonPath("$[1].name").value("Key B"));
        }

        @Test
        @DisplayName("should return empty list when no keys exist for service")
        void getKeys_Empty_Returns200() throws Exception {
            // Given
            UUID logServiceId = UUID.randomUUID();
            when(ingestionKeyService.getKeysForCurrentTenant(logServiceId)).thenReturn(List.of());

            // When/Then
            mockMvc.perform(get("/ingestion-keys/service/{serviceId}", logServiceId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$").isEmpty());
        }
    }

    @Nested
    @DisplayName("DELETE /ingestion-keys/{id}")
    class RevokeKeyTests {

        @Test
        @DisplayName("should revoke key and return 204")
        void revokeKey_Success_Returns204() throws Exception {
            // Given
            UUID keyId = UUID.randomUUID();

            doNothing().when(ingestionKeyService).revokeKey(keyId);

            // When/Then
            mockMvc.perform(delete("/ingestion-keys/{id}", keyId))
                    .andExpect(status().isNoContent());

            verify(ingestionKeyService).revokeKey(keyId);
        }

        @Test
        @DisplayName("should return 404 when key not found")
        void revokeKey_NotFound_Returns404() throws Exception {
            // Given
            UUID keyId = UUID.randomUUID();

            doThrow(new ApiException(ErrorCode.INGESTION_KEY_NOT_FOUND))
                    .when(ingestionKeyService).revokeKey(keyId);

            // When/Then
            mockMvc.perform(delete("/ingestion-keys/{id}", keyId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("INGESTION_KEY_NOT_FOUND"));
        }

        @Test
        @DisplayName("should return 403 when key belongs to a different tenant")
        void revokeKey_Forbidden_Returns403() throws Exception {
            // Given
            UUID keyId = UUID.randomUUID();

            doThrow(new ApiException(ErrorCode.FORBIDDEN))
                    .when(ingestionKeyService).revokeKey(keyId);

            // When/Then
            mockMvc.perform(delete("/ingestion-keys/{id}", keyId))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }
    }
}

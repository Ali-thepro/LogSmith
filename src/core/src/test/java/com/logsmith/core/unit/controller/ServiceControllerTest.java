package com.logsmith.core.unit.controller;

import com.logsmith.core.config.SecurityConfig;
import com.logsmith.core.controller.ServiceController;
import com.logsmith.core.dto.request.CreateServiceRequest;
import com.logsmith.core.dto.request.UpdateServiceRequest;
import com.logsmith.core.dto.response.ServiceResponse;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.exception.GlobalExceptionHandler;
import com.logsmith.core.service.LogServiceService;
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

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ServiceController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("ServiceController Tests")
class ServiceControllerTest extends BaseControllerTest {

    @MockitoBean
    private LogServiceService logServiceService;

    @Nested
    @DisplayName("POST /services")
    class CreateServiceTests {

        @Test
        @DisplayName("should create service and return 201")
        void createService_Success_Returns201() throws Exception {
            // Given
            CreateServiceRequest request = TestDataFactory.createCreateServiceRequest();
            ServiceResponse response = ServiceResponse.builder()
                    .id(UUID.randomUUID())
                    .tenantId(UUID.randomUUID())
                    .name(request.getName())
                    .description(request.getDescription())
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();

            when(logServiceService.createService(any(CreateServiceRequest.class))).thenReturn(response);

            // When/Then
            mockMvc.perform(post("/services")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.name").value(request.getName()))
                    .andExpect(jsonPath("$.description").value(request.getDescription()))
                    .andExpect(jsonPath("$.id").exists());
        }

        @Test
        @DisplayName("should return 400 for missing name")
        void createService_MissingName_Returns400() throws Exception {
            // Given
            CreateServiceRequest request = CreateServiceRequest.builder()
                    .name(null)
                    .description("Some description")
                    .build();

            // When/Then
            mockMvc.perform(post("/services")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors.name").exists());
        }

        @Test
        @DisplayName("should return 400 for blank name")
        void createService_BlankName_Returns400() throws Exception {
            // Given
            CreateServiceRequest request = CreateServiceRequest.builder()
                    .name("   ")
                    .description("Some description")
                    .build();

            // When/Then
            mockMvc.perform(post("/services")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors.name").exists());
        }

        @Test
        @DisplayName("should return 400 for missing description")
        void createService_MissingDescription_Returns400() throws Exception {
            // Given
            CreateServiceRequest request = CreateServiceRequest.builder()
                    .name("My Service")
                    .description(null)
                    .build();

            // When/Then
            mockMvc.perform(post("/services")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors.description").exists());
        }

        @Test
        @DisplayName("should return 409 when service name already exists")
        void createService_ServiceExists_Returns409() throws Exception {
            // Given
            CreateServiceRequest request = TestDataFactory.createCreateServiceRequest();

            when(logServiceService.createService(any(CreateServiceRequest.class)))
                    .thenThrow(new ApiException(ErrorCode.SERVICE_EXISTS));

            // When/Then
            mockMvc.perform(post("/services")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("SERVICE_EXISTS"));
        }

        @Test
        @DisplayName("should return 400 for invalid JSON body")
        void createService_InvalidJson_Returns400() throws Exception {
            // Given
            String invalidJson = "not valid json";

            // When/Then
            mockMvc.perform(post("/services")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidJson))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
    }

    @Nested
    @DisplayName("GET /services")
    class GetServicesTests {

        @Test
        @DisplayName("should return list of services")
        void getServices_Success_Returns200() throws Exception {
            // Given
            UUID tenantId = UUID.randomUUID();
            List<ServiceResponse> services = List.of(
                    ServiceResponse.builder().id(UUID.randomUUID()).tenantId(tenantId)
                            .name("Service A").description("Desc A").build(),
                    ServiceResponse.builder().id(UUID.randomUUID()).tenantId(tenantId)
                            .name("Service B").description("Desc B").build()
            );

            when(logServiceService.getServices()).thenReturn(services);

            // When/Then
            mockMvc.perform(get("/services"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$[0].name").value("Service A"))
                    .andExpect(jsonPath("$[1].name").value("Service B"));
        }

        @Test
        @DisplayName("should return empty list when no services exist")
        void getServices_Empty_Returns200() throws Exception {
            // Given
            when(logServiceService.getServices()).thenReturn(List.of());

            // When/Then
            mockMvc.perform(get("/services"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$").isEmpty());
        }
    }

    @Nested
    @DisplayName("GET /services/{id}")
    class GetServiceByIdTests {

        @Test
        @DisplayName("should return service by id")
        void getServiceById_Success_Returns200() throws Exception {
            // Given
            UUID serviceId = UUID.randomUUID();
            ServiceResponse response = ServiceResponse.builder()
                    .id(serviceId)
                    .tenantId(UUID.randomUUID())
                    .name("Test Service")
                    .description("Test Description")
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();

            when(logServiceService.getServiceById(serviceId)).thenReturn(response);

            // When/Then
            mockMvc.perform(get("/services/{id}", serviceId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(serviceId.toString()))
                    .andExpect(jsonPath("$.name").value("Test Service"));
        }

        @Test
        @DisplayName("should return 404 when service not found")
        void getServiceById_NotFound_Returns404() throws Exception {
            // Given
            UUID serviceId = UUID.randomUUID();

            when(logServiceService.getServiceById(serviceId))
                    .thenThrow(new ApiException(ErrorCode.SERVICE_NOT_FOUND));

            // When/Then
            mockMvc.perform(get("/services/{id}", serviceId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("SERVICE_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("PUT /services/{id}")
    class UpdateServiceTests {

        @Test
        @DisplayName("should update service and return 200")
        void updateService_Success_Returns200() throws Exception {
            // Given
            UUID serviceId = UUID.randomUUID();
            UpdateServiceRequest request = TestDataFactory.createUpdateServiceRequest();
            ServiceResponse response = ServiceResponse.builder()
                    .id(serviceId)
                    .tenantId(UUID.randomUUID())
                    .name(request.getName())
                    .description(request.getDescription())
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();

            when(logServiceService.updateService(eq(serviceId), any(UpdateServiceRequest.class)))
                    .thenReturn(response);

            // When/Then
            mockMvc.perform(put("/services/{id}", serviceId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(serviceId.toString()))
                    .andExpect(jsonPath("$.name").value(request.getName()))
                    .andExpect(jsonPath("$.description").value(request.getDescription()));
        }

        @Test
        @DisplayName("should return 404 when service not found")
        void updateService_NotFound_Returns404() throws Exception {
            // Given
            UUID serviceId = UUID.randomUUID();
            UpdateServiceRequest request = TestDataFactory.createUpdateServiceRequest();

            when(logServiceService.updateService(eq(serviceId), any(UpdateServiceRequest.class)))
                    .thenThrow(new ApiException(ErrorCode.SERVICE_NOT_FOUND));

            // When/Then
            mockMvc.perform(put("/services/{id}", serviceId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("SERVICE_NOT_FOUND"));
        }

        @Test
        @DisplayName("should return 409 when new name conflicts with an existing service")
        void updateService_NameConflict_Returns409() throws Exception {
            // Given
            UUID serviceId = UUID.randomUUID();
            UpdateServiceRequest request = TestDataFactory.createUpdateServiceRequest();

            when(logServiceService.updateService(eq(serviceId), any(UpdateServiceRequest.class)))
                    .thenThrow(new ApiException(ErrorCode.SERVICE_EXISTS));

            // When/Then
            mockMvc.perform(put("/services/{id}", serviceId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("SERVICE_EXISTS"));
        }

        @Test
        @DisplayName("should return 400 for invalid JSON body")
        void updateService_InvalidJson_Returns400() throws Exception {
            // Given
            UUID serviceId = UUID.randomUUID();
            String invalidJson = "not valid json";

            // When/Then
            mockMvc.perform(put("/services/{id}", serviceId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidJson))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
    }

    @Nested
    @DisplayName("DELETE /services/{id}")
    class DeleteServiceTests {

        @Test
        @DisplayName("should delete service and return 204")
        void deleteService_Success_Returns204() throws Exception {
            // Given
            UUID serviceId = UUID.randomUUID();

            doNothing().when(logServiceService).deleteService(serviceId);

            // When/Then
            mockMvc.perform(delete("/services/{id}", serviceId))
                    .andExpect(status().isNoContent());

            verify(logServiceService).deleteService(serviceId);
        }

        @Test
        @DisplayName("should return 404 when service not found")
        void deleteService_NotFound_Returns404() throws Exception {
            // Given
            UUID serviceId = UUID.randomUUID();

            doThrow(new ApiException(ErrorCode.SERVICE_NOT_FOUND))
                    .when(logServiceService).deleteService(serviceId);

            // When/Then
            mockMvc.perform(delete("/services/{id}", serviceId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("SERVICE_NOT_FOUND"));
        }
    }
}

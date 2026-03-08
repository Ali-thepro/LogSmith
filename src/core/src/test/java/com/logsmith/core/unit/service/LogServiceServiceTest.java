package com.logsmith.core.unit.service;

import com.logsmith.core.dto.request.CreateServiceRequest;
import com.logsmith.core.dto.request.UpdateServiceRequest;
import com.logsmith.core.dto.response.ServiceResponse;
import com.logsmith.core.entity.LogService;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.IngestionKeyRepository;
import com.logsmith.core.repository.LogServiceRepository;
import com.logsmith.core.repository.ParserProfileRepository;
import com.logsmith.core.repository.TenantRepository;
import com.logsmith.core.service.LogServiceService;
import com.logsmith.core.service.TenantService;
import com.logsmith.core.unit.base.BaseUnitTest;
import com.logsmith.core.util.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("LogServiceService Tests")
class LogServiceServiceTest extends BaseUnitTest {

    @Mock
    private LogServiceRepository logServiceRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private TenantService tenantService;

    @Mock
    private ParserProfileRepository parserProfileRepository;

    @Mock
    private IngestionKeyRepository ingestionKeyRepository;

    @InjectMocks
    private LogServiceService logServiceService;

    private Tenant tenant;

    @BeforeEach
    void setUp() {
        tenant = TestDataFactory.createTenant();
        lenient().when(tenantService.getCurrentTenantEntity()).thenReturn(tenant);
        lenient().when(parserProfileRepository.findByLogService(any())).thenReturn(List.of());
        lenient().when(ingestionKeyRepository.findByTenantAndLogServiceId(any(), any())).thenReturn(List.of());
    }

    @Nested
    @DisplayName("createService()")
    class CreateServiceTests {

        @Test
        @DisplayName("should create service successfully")
        void createService_Success() {
            // Given
            CreateServiceRequest request = TestDataFactory.createCreateServiceRequest();
            LogService logService = TestDataFactory.createLogService(tenant);

            when(logServiceRepository.existsByNameAndTenant(request.getName(), tenant)).thenReturn(false);
            when(logServiceRepository.save(any(LogService.class))).thenReturn(logService);

            // When
            ServiceResponse response = logServiceService.createService(request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getName()).isEqualTo(logService.getName());
            assertThat(response.getDescription()).isEqualTo(logService.getDescription());
            verify(logServiceRepository).save(any(LogService.class));
        }

        @Test
        @DisplayName("should throw ServiceExists when name is already taken for the tenant")
        void createService_DuplicateName_ThrowsServiceExists() {
            // Given
            CreateServiceRequest request = TestDataFactory.createCreateServiceRequest();

            when(logServiceRepository.existsByNameAndTenant(request.getName(), tenant)).thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> logServiceService.createService(request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.SERVICE_EXISTS));

            verify(logServiceRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("getServices()")
    class GetServicesTests {

        @Test
        @DisplayName("should return mapped list of services for the current tenant")
        void getServices_Success() {
            // Given
            LogService s1 = TestDataFactory.createLogService(tenant);
            LogService s2 = TestDataFactory.createLogService(tenant);

            when(logServiceRepository.findByTenant(tenant)).thenReturn(List.of(s1, s2));

            // When
            List<ServiceResponse> result = logServiceService.getServices();

            // Then
            assertThat(result).hasSize(2);
            assertThat(result.get(0).getName()).isEqualTo(s1.getName());
            assertThat(result.get(1).getName()).isEqualTo(s2.getName());
        }

        @Test
        @DisplayName("should return empty list when tenant has no services")
        void getServices_Empty_ReturnsEmptyList() {
            // Given
            when(logServiceRepository.findByTenant(tenant)).thenReturn(List.of());

            // When
            List<ServiceResponse> result = logServiceService.getServices();

            // Then
            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("getServiceById()")
    class GetServiceByIdTests {

        @Test
        @DisplayName("should return service by id when it belongs to the current tenant")
        void getServiceById_Success() {
            // Given
            LogService logService = TestDataFactory.createLogService(tenant);
            UUID serviceId = logService.getId();

            when(logServiceRepository.findByIdAndTenant(serviceId, tenant)).thenReturn(Optional.of(logService));

            // When
            ServiceResponse response = logServiceService.getServiceById(serviceId);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(serviceId);
            assertThat(response.getName()).isEqualTo(logService.getName());
        }

        @Test
        @DisplayName("should throw ServiceNotFound when service does not exist for the tenant")
        void getServiceById_NotFound_ThrowsServiceNotFound() {
            // Given
            UUID serviceId = UUID.randomUUID();

            when(logServiceRepository.findByIdAndTenant(serviceId, tenant)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> logServiceService.getServiceById(serviceId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.SERVICE_NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("updateService()")
    class UpdateServiceTests {

        @Test
        @DisplayName("should update name and description successfully")
        void updateService_Success() {
            // Given
            LogService logService = TestDataFactory.createLogService(tenant);
            UUID serviceId = logService.getId();
            UpdateServiceRequest request = TestDataFactory.createUpdateServiceRequest();

            when(logServiceRepository.findByIdAndTenant(serviceId, tenant)).thenReturn(Optional.of(logService));
            when(logServiceRepository.existsByNameAndTenant(request.getName(), tenant)).thenReturn(false);
            when(logServiceRepository.save(any(LogService.class))).thenAnswer(inv -> inv.getArgument(0));

            // When
            ServiceResponse response = logServiceService.updateService(serviceId, request);

            // Then
            assertThat(response.getName()).isEqualTo(request.getName());
            assertThat(response.getDescription()).isEqualTo(request.getDescription());
        }

        @Test
        @DisplayName("should throw ServiceExists when the new name is already taken by another service")
        void updateService_NameConflict_ThrowsServiceExists() {
            // Given
            LogService logService = TestDataFactory.createLogService(tenant);
            UUID serviceId = logService.getId();
            UpdateServiceRequest request = UpdateServiceRequest.builder()
                    .name("Conflicting Name")
                    .build();

            when(logServiceRepository.findByIdAndTenant(serviceId, tenant)).thenReturn(Optional.of(logService));
            when(logServiceRepository.existsByNameAndTenant("Conflicting Name", tenant)).thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> logServiceService.updateService(serviceId, request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.SERVICE_EXISTS));
        }

        @Test
        @DisplayName("should skip duplicate-name check when name is unchanged")
        void updateService_SameName_NoConflictCheck() {
            // Given
            LogService logService = TestDataFactory.createLogService(tenant);
            UUID serviceId = logService.getId();
            UpdateServiceRequest request = UpdateServiceRequest.builder()
                    .name(logService.getName())
                    .build();

            when(logServiceRepository.findByIdAndTenant(serviceId, tenant)).thenReturn(Optional.of(logService));
            when(logServiceRepository.save(any(LogService.class))).thenAnswer(inv -> inv.getArgument(0));

            // When
            logServiceService.updateService(serviceId, request);

            // Then
            verify(logServiceRepository, never()).existsByNameAndTenant(any(), any());
        }

        @Test
        @DisplayName("should throw ServiceNotFound when service does not exist")
        void updateService_NotFound_ThrowsServiceNotFound() {
            // Given
            UUID serviceId = UUID.randomUUID();
            UpdateServiceRequest request = TestDataFactory.createUpdateServiceRequest();

            when(logServiceRepository.findByIdAndTenant(serviceId, tenant)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> logServiceService.updateService(serviceId, request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.SERVICE_NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("deleteService()")
    class DeleteServiceTests {

        @Test
        @DisplayName("should delete service and call repository delete")
        void deleteService_Success() {
            // Given
            LogService logService = TestDataFactory.createLogService(tenant);
            UUID serviceId = logService.getId();

            when(logServiceRepository.findByIdAndTenant(serviceId, tenant)).thenReturn(Optional.of(logService));

            // When
            logServiceService.deleteService(serviceId);

            // Then
            verify(logServiceRepository).delete(logService);
        }

        @Test
        @DisplayName("should throw ServiceNotFound when service does not exist")
        void deleteService_NotFound_ThrowsServiceNotFound() {
            // Given
            UUID serviceId = UUID.randomUUID();

            when(logServiceRepository.findByIdAndTenant(serviceId, tenant)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> logServiceService.deleteService(serviceId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.SERVICE_NOT_FOUND));
        }
    }
}

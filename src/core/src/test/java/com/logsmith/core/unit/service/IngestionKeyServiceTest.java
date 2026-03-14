package com.logsmith.core.unit.service;

import com.logsmith.core.dto.request.IngestionKeyRequest;
import com.logsmith.core.dto.response.IngestionKeyResponse;
import com.logsmith.core.dto.response.IngestionKeyValidationResponse;
import com.logsmith.core.entity.IngestionKey;
import com.logsmith.core.entity.LogService;
import com.logsmith.core.entity.ParserProfile;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.IngestionKeyRepository;
import com.logsmith.core.repository.LogServiceRepository;
import com.logsmith.core.repository.ParserProfileRepository;
import com.logsmith.core.service.IngestionKeyService;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("IngestionKeyService Tests")
class IngestionKeyServiceTest extends BaseUnitTest {

    @Mock
    private IngestionKeyRepository ingestionKeyRepository;

    @Mock
    private LogServiceRepository logServiceRepository;

    @Mock
    private ParserProfileRepository parserProfileRepository;

    @Mock
    private TenantService tenantService;

    @InjectMocks
    private IngestionKeyService ingestionKeyService;

    private Tenant tenant;
    private LogService logService;

    @BeforeEach
    void setUp() {
        tenant = TestDataFactory.createTenant();
        logService = TestDataFactory.createLogService(tenant);
        lenient().when(tenantService.getCurrentTenantEntity()).thenReturn(tenant);
    }

    @Nested
    @DisplayName("createIngestionKey()")
    class CreateIngestionKeyTests {

        @Test
        @DisplayName("should generate a key starting with lsk_, 68 chars long, with keyPrefix being first 8 chars")
        void createKey_Success() {
            // Given
            IngestionKeyRequest request = TestDataFactory.createIngestionKeyRequest("My Key", logService.getId());
            IngestionKey savedKey = TestDataFactory.createIngestionKey(tenant, logService);

            when(logServiceRepository.findById(logService.getId())).thenReturn(Optional.of(logService));
            when(ingestionKeyRepository.save(any(IngestionKey.class))).thenReturn(savedKey);

            // When
            IngestionKeyResponse response = ingestionKeyService.createIngestionKey(request);

            // Then
            assertThat(response.getKey()).startsWith("lsk_");
            assertThat(response.getKey()).hasSize(68);
            assertThat(response.getKeyPrefix()).isEqualTo(response.getKey().substring(0, 8));
            assertThat(response.getServiceId()).isEqualTo(logService.getId());
            verify(ingestionKeyRepository).save(any(IngestionKey.class));
        }

        @Test
        @DisplayName("should throw ServiceNotFound when the log service does not exist")
        void createKey_ServiceNotFound_ThrowsServiceNotFound() {
            // Given
            UUID unknownServiceId = UUID.randomUUID();
            IngestionKeyRequest request = TestDataFactory.createIngestionKeyRequest("My Key", unknownServiceId);

            when(logServiceRepository.findById(unknownServiceId)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> ingestionKeyService.createIngestionKey(request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.SERVICE_NOT_FOUND));
        }

        @Test
        @DisplayName("should throw ServiceNotFound when the log service belongs to a different tenant")
        void createKey_ServiceBelongsToDifferentTenant_ThrowsServiceNotFound() {
            // Given
            Tenant differentTenant = TestDataFactory.createTenant("other-org", "other", "Other Tenant");
            LogService serviceOfDifferentTenant = TestDataFactory.createLogService(differentTenant);
            IngestionKeyRequest request = TestDataFactory.createIngestionKeyRequest(
                    "My Key", serviceOfDifferentTenant.getId());

            when(logServiceRepository.findById(serviceOfDifferentTenant.getId()))
                    .thenReturn(Optional.of(serviceOfDifferentTenant));

            // When/Then
            assertThatThrownBy(() -> ingestionKeyService.createIngestionKey(request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.SERVICE_NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("validateKey()")
    class ValidateKeyTests {

        @Test
        @DisplayName("should return tenantId, serviceId and parserProfileId when profile exists")
        void validateKey_Success_WithParserProfile() {
            // Given
            IngestionKey key = TestDataFactory.createIngestionKey(tenant, logService);
            ParserProfile parserProfile = TestDataFactory.createParserProfile(logService);

            when(ingestionKeyRepository.findByKeyHash(anyString())).thenReturn(Optional.of(key));
            when(parserProfileRepository.findByLogService(logService)).thenReturn(List.of(parserProfile));

            // When
            IngestionKeyValidationResponse response = ingestionKeyService.validateKey("lsk_someplaintextkey");

            // Then
            assertThat(response.getTenantId()).isEqualTo(tenant.getId());
            assertThat(response.getServiceId()).isEqualTo(logService.getId());
            assertThat(response.getParserProfileId()).isEqualTo(parserProfile.getId());
        }

        @Test
        @DisplayName("should return null parserProfileId when no parser profile is associated")
        void validateKey_Success_WithoutParserProfile() {
            // Given
            IngestionKey key = TestDataFactory.createIngestionKey(tenant, logService);

            when(ingestionKeyRepository.findByKeyHash(anyString())).thenReturn(Optional.of(key));
            when(parserProfileRepository.findByLogService(logService)).thenReturn(List.of());

            // When
            IngestionKeyValidationResponse response = ingestionKeyService.validateKey("lsk_someplaintextkey");

            // Then
            assertThat(response.getTenantId()).isEqualTo(tenant.getId());
            assertThat(response.getServiceId()).isEqualTo(logService.getId());
            assertThat(response.getParserProfileId()).isNull();
        }

        @Test
        @DisplayName("should throw Unauthorized when key is blank")
        void validateKey_BlankKey_ThrowsUnauthorized() {
            // When/Then
            assertThatThrownBy(() -> ingestionKeyService.validateKey("   "))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.UNAUTHORIZED));
        }

        @Test
        @DisplayName("should throw Unauthorized when key is null")
        void validateKey_NullKey_ThrowsUnauthorized() {
            // When/Then
            assertThatThrownBy(() -> ingestionKeyService.validateKey(null))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.UNAUTHORIZED));
        }

        @Test
        @DisplayName("should throw Unauthorized when no matching hash is found")
        void validateKey_InvalidKey_ThrowsUnauthorized() {
            // Given
            when(ingestionKeyRepository.findByKeyHash(anyString())).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> ingestionKeyService.validateKey("lsk_invalidkeyvaluexxx"))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.UNAUTHORIZED));
        }
    }

    @Nested
    @DisplayName("getKeysForCurrentTenant()")
    class GetKeysForCurrentTenantTests {

        @Test
        @DisplayName("should return key list with null key field for each entry when filtered by service")
        void getKeysForCurrentTenant_Success() {
            // Given
            IngestionKey key = TestDataFactory.createIngestionKey(tenant, logService);

            when(ingestionKeyRepository.findByTenantAndLogServiceId(tenant, logService.getId()))
                    .thenReturn(List.of(key));

            // When
            List<IngestionKeyResponse> result = ingestionKeyService.getKeysForCurrentTenant(logService.getId());

            // Then
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getKey()).isNull();
            assertThat(result.get(0).getKeyPrefix()).isEqualTo(key.getKeyPrefix());
            assertThat(result.get(0).getServiceId()).isEqualTo(logService.getId());
        }

        @Test
        @DisplayName("should return empty list when service has no keys")
        void getKeysForCurrentTenant_Empty() {
            // Given
            when(ingestionKeyRepository.findByTenantAndLogServiceId(tenant, logService.getId()))
                    .thenReturn(List.of());

            // When
            List<IngestionKeyResponse> result = ingestionKeyService.getKeysForCurrentTenant(logService.getId());

            // Then
            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("revokeKey()")
    class RevokeKeyTests {

        @Test
        @DisplayName("should delete the key when it belongs to the current tenant")
        void revokeKey_Success() {
            // Given
            IngestionKey key = TestDataFactory.createIngestionKey(tenant, logService);
            UUID keyId = key.getId();

            when(ingestionKeyRepository.findById(keyId)).thenReturn(Optional.of(key));

            // When
            ingestionKeyService.revokeKey(keyId);

            // Then
            verify(ingestionKeyRepository).delete(key);
        }

        @Test
        @DisplayName("should throw IngestionKeyNotFound when key does not exist")
        void revokeKey_NotFound_ThrowsIngestionKeyNotFound() {
            // Given
            UUID keyId = UUID.randomUUID();

            when(ingestionKeyRepository.findById(keyId)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> ingestionKeyService.revokeKey(keyId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.INGESTION_KEY_NOT_FOUND));
        }

        @Test
        @DisplayName("should throw Forbidden when key belongs to a different tenant")
        void revokeKey_DifferentTenant_ThrowsForbidden() {
            // Given
            Tenant differentTenant = TestDataFactory.createTenant("other-org", "other", "Other Tenant");
            IngestionKey keyOfDifferentTenant = TestDataFactory.createIngestionKey(differentTenant, logService);
            UUID keyId = keyOfDifferentTenant.getId();

            when(ingestionKeyRepository.findById(keyId)).thenReturn(Optional.of(keyOfDifferentTenant));

            // When/Then
            assertThatThrownBy(() -> ingestionKeyService.revokeKey(keyId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.FORBIDDEN));
        }
    }
}

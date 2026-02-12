package com.logsmith.core.unit.service;

import com.logsmith.core.dto.request.CreateParserProfileRequest;
import com.logsmith.core.dto.request.UpdateParserProfileRequest;
import com.logsmith.core.dto.response.ParserProfileHistoryResponse;
import com.logsmith.core.dto.response.ParserProfileResponse;
import com.logsmith.core.entity.LogFormat;
import com.logsmith.core.entity.LogService;
import com.logsmith.core.entity.ParserProfile;
import com.logsmith.core.entity.ParserProfileHistory;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.LogServiceRepository;
import com.logsmith.core.repository.ParserProfileHistoryRepository;
import com.logsmith.core.repository.ParserProfileRepository;
import com.logsmith.core.service.ParserProfileService;
import com.logsmith.core.service.TenantService;
import com.logsmith.core.unit.base.BaseUnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@DisplayName("ParserProfileService Tests")
class ParserProfileServiceTest extends BaseUnitTest {

    @Mock
    private ParserProfileRepository parserProfileRepository;

    @Mock
    private ParserProfileHistoryRepository parserProfileHistoryRepository;

    @Mock
    private LogServiceRepository logServiceRepository;

    @Mock
    private TenantService tenantService;

    @InjectMocks
    private ParserProfileService parserProfileService;

    private Tenant testTenant;
    private LogService testLogService;
    private CreateParserProfileRequest createRequest;

    @BeforeEach
    void setUp() {
        testTenant = createTestTenant();
        testLogService = createTestLogService(testTenant);
        createRequest = createTestCreateRequest(testLogService.getId());
    }

    @Nested
    @DisplayName("createProfile()")
    class CreateProfileTests {

        @Test
        @DisplayName("should create parser profile successfully")
        void createProfile_Success_CreatesProfile() {
            // Given
            ParserProfile savedProfile = createTestParserProfile(testLogService);
            ParserProfileHistory savedHistory = createTestHistory(savedProfile);

            when(tenantService.getCurrentTenantEntity()).thenReturn(testTenant);
            when(logServiceRepository.findByIdAndTenant(createRequest.getServiceId(), testTenant)).thenReturn(Optional.of(testLogService));
            when(parserProfileRepository.existsByLogService(testLogService)).thenReturn(false);
            when(parserProfileRepository.save(any(ParserProfile.class))).thenReturn(savedProfile);
            when(parserProfileHistoryRepository.save(any(ParserProfileHistory.class))).thenReturn(savedHistory);

            // When
            ParserProfileResponse response = parserProfileService.createProfile(createRequest);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(savedProfile.getId());
            assertThat(response.getName()).isEqualTo(createRequest.getName());
            assertThat(response.getServiceId()).isEqualTo(testLogService.getId());
            assertThat(response.getFormat()).isEqualTo(createRequest.getFormat());
            assertThat(response.getVersion()).isEqualTo(1);

            ArgumentCaptor<ParserProfile> profileCaptor = ArgumentCaptor.forClass(ParserProfile.class);
            verify(parserProfileRepository).save(profileCaptor.capture());
            ParserProfile capturedProfile = profileCaptor.getValue();
            assertThat(capturedProfile.getName()).isEqualTo(createRequest.getName());
            assertThat(capturedProfile.getLogService()).isEqualTo(testLogService);
            verify(parserProfileHistoryRepository).save(any(ParserProfileHistory.class));
        }

        @Test
        @DisplayName("should throw exception when log service not found")
        void createProfile_ServiceNotFound_ThrowsApiException() {
            // Given
            when(tenantService.getCurrentTenantEntity()).thenReturn(testTenant);
            when(logServiceRepository.findByIdAndTenant(createRequest.getServiceId(), testTenant)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> parserProfileService.createProfile(createRequest))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.SERVICE_NOT_FOUND);
                    });

            verify(parserProfileRepository, never()).save(any());
        }

        @Test
        @DisplayName("should throw exception when parser profile already exists for log service")
        void createProfile_ProfileExists_ThrowsApiException() {
            // Given
            when(tenantService.getCurrentTenantEntity()).thenReturn(testTenant);
            when(logServiceRepository.findByIdAndTenant(createRequest.getServiceId(), testTenant)).thenReturn(Optional.of(testLogService));
            when(parserProfileRepository.existsByLogService(testLogService)).thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> parserProfileService.createProfile(createRequest))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> {
                        ApiException apiEx = (ApiException) ex;
                        assertThat(apiEx.getErrorCode()).isEqualTo(ErrorCode.PARSER_PROFILE_EXISTS);
                    });

            verify(parserProfileRepository, never()).save(any());
        }
    }

    // Helper methods
    private Tenant createTestTenant() {
        Tenant tenant = Tenant.builder()
                .keycloakOrgId(UUID.randomUUID().toString())
                .alias("test-tenant")
                .name("Test Tenant")
                .isActive(true)
                .build();
        setEntityId(tenant);
        return tenant;
    }

    private LogService createTestLogService(Tenant tenant) {
        LogService logService = LogService.builder()
                .tenant(tenant)
                .name("Test Service")
                .description("Test Description")
                .build();
        setEntityId(logService);
        return logService;
    }

    private CreateParserProfileRequest createTestCreateRequest(UUID serviceId) {
        return CreateParserProfileRequest.builder()
                .serviceId(serviceId)
                .name("Test Profile")
                .description("Test Description")
                .parsingRules("{\"rule\": \"test\"}")
                .format(LogFormat.JSON)
                .timestampField("timestamp")
                .timestampFormat("yyyy-MM-dd HH:mm:ss")
                .sampleLogs("[\"sample1\", \"sample2\"]")
                .formatDetails("{\"detail\": \"test\"}")
                .build();
    }

    private ParserProfile createTestParserProfile(LogService logService) {
        ParserProfile profile = ParserProfile.builder()
                .logService(logService)
                .name("Test Profile")
                .description("Test Description")
                .parsingRules("{\"rule\": \"test\"}")
                .format(LogFormat.JSON)
                .timestampField("timestamp")
                .timestampFormat("yyyy-MM-dd HH:mm:ss")
                .sampleLogs("[\"sample1\", \"sample2\"]")
                .formatDetails("{\"detail\": \"test\"}")
                .version(1)
                .build();
        setEntityId(profile);
        return profile;
    }

    private ParserProfileHistory createTestHistory(ParserProfile profile) {
        ParserProfileHistory history = ParserProfileHistory.fromProfile(profile, DEFAULT_EMAIL);
        history.setParserProfile(profile);
        setEntityId(history);
        return history;
    }

    private void setEntityId(Object entity) {
        try {
            var idField = entity.getClass().getSuperclass().getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(entity, UUID.randomUUID());

            var createdAtField = entity.getClass().getSuperclass().getDeclaredField("createdAt");
            createdAtField.setAccessible(true);
            createdAtField.set(entity, java.time.Instant.now());

            var updatedAtField = entity.getClass().getSuperclass().getDeclaredField("updatedAt");
            updatedAtField.setAccessible(true);
            updatedAtField.set(entity, java.time.Instant.now());
        } catch (Exception e) {
            throw new RuntimeException("Failed to set entity ID", e);
        }
    }
}

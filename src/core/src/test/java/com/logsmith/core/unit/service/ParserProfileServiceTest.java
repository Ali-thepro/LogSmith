package com.logsmith.core.unit.service;

import com.logsmith.core.dto.request.CreateParserProfileRequest;
import com.logsmith.core.dto.request.UpdateParserProfileRequest;
import com.logsmith.core.dto.response.ParserProfileHistoryResponse;
import com.logsmith.core.dto.response.ParserProfileResponse;
import com.logsmith.core.entity.LogService;
import com.logsmith.core.entity.ParserProfile;
import com.logsmith.core.entity.ParserProfileHistory;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.LogServiceRepository;
import com.logsmith.core.repository.ParserProfileHistoryRepository;
import com.logsmith.core.repository.ParserProfileRepository;
import com.logsmith.core.service.FieldExtractionService;
import com.logsmith.core.service.ParserProfileService;
import com.logsmith.core.service.TenantService;
import com.logsmith.core.unit.base.BaseUnitTest;
import com.logsmith.core.util.TestDataFactory;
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
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

    @Mock
    private FieldExtractionService fieldExtractionService;

    @InjectMocks
    private ParserProfileService parserProfileService;

    private Tenant tenant;
    private LogService logService;

    @BeforeEach
    void setUp() {
        tenant = TestDataFactory.createTenant();
        logService = TestDataFactory.createLogService(tenant);
        lenient().when(tenantService.getCurrentTenantEntity()).thenReturn(tenant);
        lenient().when(fieldExtractionService.extractFields(any(), any())).thenReturn("[]");
    }

    @Nested
    @DisplayName("createProfile()")
    class CreateProfileTests {

        @Test
        @DisplayName("should save profile and create initial history with version 1 and current user email")
        void createProfile_Success() {
            // Given
            CreateParserProfileRequest request =
                    TestDataFactory.createCreateParserProfileRequest(logService.getId());
            ParserProfile savedProfile = TestDataFactory.createParserProfile(logService);

            when(logServiceRepository.findByIdAndTenant(logService.getId(), tenant))
                    .thenReturn(Optional.of(logService));
            when(parserProfileRepository.existsByLogService(logService)).thenReturn(false);
            when(parserProfileRepository.save(any(ParserProfile.class))).thenReturn(savedProfile);

            // When
            ParserProfileResponse response = parserProfileService.createProfile(request);

            // Then
            assertThat(response).isNotNull();
            verify(parserProfileRepository).save(any(ParserProfile.class));

            ArgumentCaptor<ParserProfileHistory> historyCaptor =
                    ArgumentCaptor.forClass(ParserProfileHistory.class);
            verify(parserProfileHistoryRepository).save(historyCaptor.capture());
            assertThat(historyCaptor.getValue().getVersion()).isEqualTo(1);
            assertThat(historyCaptor.getValue().getChangedBy()).isEqualTo(DEFAULT_EMAIL);
        }

        @Test
        @DisplayName("should throw ServiceNotFound when the log service does not belong to the current tenant")
        void createProfile_ServiceNotFound_ThrowsServiceNotFound() {
            // Given
            CreateParserProfileRequest request =
                    TestDataFactory.createCreateParserProfileRequest(logService.getId());

            when(logServiceRepository.findByIdAndTenant(logService.getId(), tenant))
                    .thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> parserProfileService.createProfile(request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.SERVICE_NOT_FOUND));
        }

        @Test
        @DisplayName("should throw ParserProfileExists when a profile already exists for the service")
        void createProfile_ProfileAlreadyExists_ThrowsParserProfileExists() {
            // Given
            CreateParserProfileRequest request =
                    TestDataFactory.createCreateParserProfileRequest(logService.getId());

            when(logServiceRepository.findByIdAndTenant(logService.getId(), tenant))
                    .thenReturn(Optional.of(logService));
            when(parserProfileRepository.existsByLogService(logService)).thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> parserProfileService.createProfile(request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.PARSER_PROFILE_EXISTS));
        }
    }

    @Nested
    @DisplayName("getProfiles()")
    class GetProfilesTests {

        @Test
        @DisplayName("should return all profiles for the current tenant's services")
        void getProfiles_Success() {
            // Given
            ParserProfile profile = TestDataFactory.createParserProfile(logService);

            when(logServiceRepository.findByTenant(tenant)).thenReturn(List.of(logService));
            when(parserProfileRepository.findByLogService(logService)).thenReturn(List.of(profile));

            // When
            List<ParserProfileResponse> result = parserProfileService.getProfiles();

            // Then
            assertThat(result).hasSize(1);
            assertThat(result.get(0).getName()).isEqualTo(profile.getName());
        }

        @Test
        @DisplayName("should return empty list when tenant has no services")
        void getProfiles_Empty_ReturnsEmptyList() {
            // Given
            when(logServiceRepository.findByTenant(tenant)).thenReturn(List.of());

            // When
            List<ParserProfileResponse> result = parserProfileService.getProfiles();

            // Then
            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("getProfileById()")
    class GetProfileByIdTests {

        @Test
        @DisplayName("should return profile when it belongs to the current tenant")
        void getProfileById_Success() {
            // Given
            ParserProfile profile = TestDataFactory.createParserProfile(logService);
            UUID profileId = profile.getId();

            when(parserProfileRepository.findById(profileId)).thenReturn(Optional.of(profile));

            // When
            ParserProfileResponse response = parserProfileService.getProfileById(profileId);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo(profileId);
        }

        @Test
        @DisplayName("should throw ParserProfileNotFound when profile does not exist")
        void getProfileById_NotFound_ThrowsParserProfileNotFound() {
            // Given
            UUID profileId = UUID.randomUUID();

            when(parserProfileRepository.findById(profileId)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> parserProfileService.getProfileById(profileId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.PARSER_PROFILE_NOT_FOUND));
        }

        @Test
        @DisplayName("should throw ParserProfileNotFound when profile belongs to a different tenant")
        void getProfileById_DifferentTenant_ThrowsParserProfileNotFound() {
            // Given
            Tenant differentTenant = TestDataFactory.createTenant("other-org", "other", "Other Tenant");
            LogService otherLogService = TestDataFactory.createLogService(differentTenant);
            ParserProfile profile = TestDataFactory.createParserProfile(otherLogService);
            UUID profileId = profile.getId();

            when(parserProfileRepository.findById(profileId)).thenReturn(Optional.of(profile));

            // When/Then
            assertThatThrownBy(() -> parserProfileService.getProfileById(profileId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.PARSER_PROFILE_NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("updateProfile()")
    class UpdateProfileTests {

        @Test
        @DisplayName("should increment version and save history on successful update")
        void updateProfile_Success() {
            // Given
            ParserProfile profile = TestDataFactory.createParserProfile(logService);
            UUID profileId = profile.getId();
            UpdateParserProfileRequest request = TestDataFactory.createUpdateParserProfileRequest();

            when(parserProfileRepository.findById(profileId)).thenReturn(Optional.of(profile));
            when(parserProfileRepository.existsByNameAndLogService(request.getName(), logService))
                    .thenReturn(false);
            when(parserProfileRepository.save(any(ParserProfile.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            ParserProfileResponse response = parserProfileService.updateProfile(profileId, request);

            // Then
            assertThat(response.getVersion()).isEqualTo(2);
            verify(parserProfileHistoryRepository).save(any(ParserProfileHistory.class));
        }

        @Test
        @DisplayName("should throw ParserProfileNotFound when profile does not exist")
        void updateProfile_NotFound_ThrowsParserProfileNotFound() {
            // Given
            UUID profileId = UUID.randomUUID();
            UpdateParserProfileRequest request = TestDataFactory.createUpdateParserProfileRequest();

            when(parserProfileRepository.findById(profileId)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> parserProfileService.updateProfile(profileId, request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.PARSER_PROFILE_NOT_FOUND));
        }

        @Test
        @DisplayName("should throw ParserProfileNotFound when profile belongs to a different tenant")
        void updateProfile_DifferentTenant_ThrowsParserProfileNotFound() {
            // Given
            Tenant differentTenant = TestDataFactory.createTenant("other-org", "other", "Other Tenant");
            LogService otherLogService = TestDataFactory.createLogService(differentTenant);
            ParserProfile profile = TestDataFactory.createParserProfile(otherLogService);
            UUID profileId = profile.getId();
            UpdateParserProfileRequest request = TestDataFactory.createUpdateParserProfileRequest();

            when(parserProfileRepository.findById(profileId)).thenReturn(Optional.of(profile));

            // When/Then
            assertThatThrownBy(() -> parserProfileService.updateProfile(profileId, request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.PARSER_PROFILE_NOT_FOUND));
        }

        @Test
        @DisplayName("should throw ParserProfileExists when the new name is already taken")
        void updateProfile_NameConflict_ThrowsParserProfileExists() {
            // Given
            ParserProfile profile = TestDataFactory.createParserProfile(logService);
            UUID profileId = profile.getId();
            UpdateParserProfileRequest request = UpdateParserProfileRequest.builder()
                    .name("Conflicting Name")
                    .build();

            when(parserProfileRepository.findById(profileId)).thenReturn(Optional.of(profile));
            when(parserProfileRepository.existsByNameAndLogService("Conflicting Name", logService))
                    .thenReturn(true);

            // When/Then
            assertThatThrownBy(() -> parserProfileService.updateProfile(profileId, request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.PARSER_PROFILE_EXISTS));
        }
    }

    @Nested
    @DisplayName("deleteProfile()")
    class DeleteProfileTests {

        @Test
        @DisplayName("should delete profile when it belongs to the current tenant")
        void deleteProfile_Success() {
            // Given
            ParserProfile profile = TestDataFactory.createParserProfile(logService);
            UUID profileId = profile.getId();

            when(parserProfileRepository.findById(profileId)).thenReturn(Optional.of(profile));

            // When
            parserProfileService.deleteProfile(profileId);

            // Then
            verify(parserProfileRepository).delete(profile);
        }

        @Test
        @DisplayName("should throw ParserProfileNotFound when profile does not exist")
        void deleteProfile_NotFound_ThrowsParserProfileNotFound() {
            // Given
            UUID profileId = UUID.randomUUID();

            when(parserProfileRepository.findById(profileId)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> parserProfileService.deleteProfile(profileId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.PARSER_PROFILE_NOT_FOUND));
        }

        @Test
        @DisplayName("should throw ParserProfileNotFound when profile belongs to a different tenant")
        void deleteProfile_DifferentTenant_ThrowsParserProfileNotFound() {
            // Given
            Tenant differentTenant = TestDataFactory.createTenant("other-org", "other", "Other Tenant");
            LogService otherLogService = TestDataFactory.createLogService(differentTenant);
            ParserProfile profile = TestDataFactory.createParserProfile(otherLogService);
            UUID profileId = profile.getId();

            when(parserProfileRepository.findById(profileId)).thenReturn(Optional.of(profile));

            // When/Then
            assertThatThrownBy(() -> parserProfileService.deleteProfile(profileId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.PARSER_PROFILE_NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("getProfileHistory()")
    class GetProfileHistoryTests {

        @Test
        @DisplayName("should return history entries ordered by version desc")
        void getProfileHistory_Success() {
            // Given
            ParserProfile profile = TestDataFactory.createParserProfile(logService);
            UUID profileId = profile.getId();
            ParserProfileHistory h2 = TestDataFactory.createParserProfileHistory(profile, 2);
            ParserProfileHistory h1 = TestDataFactory.createParserProfileHistory(profile, 1);

            when(parserProfileRepository.findById(profileId)).thenReturn(Optional.of(profile));
            when(parserProfileHistoryRepository.findByParserProfileOrderByVersionDesc(profile))
                    .thenReturn(List.of(h2, h1));

            // When
            List<ParserProfileHistoryResponse> result = parserProfileService.getProfileHistory(profileId);

            // Then
            assertThat(result).hasSize(2);
            assertThat(result.get(0).getVersion()).isEqualTo(2);
            assertThat(result.get(1).getVersion()).isEqualTo(1);
        }

        @Test
        @DisplayName("should throw ParserProfileNotFound when profile belongs to a different tenant")
        void getProfileHistory_DifferentTenant_ThrowsParserProfileNotFound() {
            // Given
            Tenant differentTenant = TestDataFactory.createTenant("other-org", "other", "Other Tenant");
            LogService otherLogService = TestDataFactory.createLogService(differentTenant);
            ParserProfile profile = TestDataFactory.createParserProfile(otherLogService);
            UUID profileId = profile.getId();

            when(parserProfileRepository.findById(profileId)).thenReturn(Optional.of(profile));

            // When/Then
            assertThatThrownBy(() -> parserProfileService.getProfileHistory(profileId))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.PARSER_PROFILE_NOT_FOUND));
        }
    }

    @Nested
    @DisplayName("rollbackToVersion()")
    class RollbackToVersionTests {

        @Test
        @DisplayName("should restore fields from history, increment version, and save new history entry")
        void rollbackToVersion_Success() {
            // Given
            ParserProfile profile = TestDataFactory.createParserProfile(logService);
            profile.setVersion(3);
            UUID profileId = profile.getId();
            int targetVersion = 1;
            ParserProfileHistory history = TestDataFactory.createParserProfileHistory(profile, targetVersion);

            when(parserProfileRepository.findById(profileId)).thenReturn(Optional.of(profile));
            when(parserProfileHistoryRepository.findByParserProfileAndVersion(profile, targetVersion))
                    .thenReturn(Optional.of(history));
            when(parserProfileRepository.save(any(ParserProfile.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            ParserProfileResponse response = parserProfileService.rollbackToVersion(profileId, targetVersion);

            // Then
            assertThat(response.getVersion()).isEqualTo(4);
            assertThat(response.getName()).isEqualTo(history.getName());

            ArgumentCaptor<ParserProfileHistory> historyCaptor =
                    ArgumentCaptor.forClass(ParserProfileHistory.class);
            verify(parserProfileHistoryRepository).save(historyCaptor.capture());
            assertThat(historyCaptor.getValue().getVersion()).isEqualTo(4);
            assertThat(historyCaptor.getValue().getChangedBy()).isEqualTo(DEFAULT_EMAIL);
        }

        @Test
        @DisplayName("should throw ParserProfileNotFound when profile does not exist")
        void rollbackToVersion_ProfileNotFound_Throws() {
            // Given
            UUID profileId = UUID.randomUUID();

            when(parserProfileRepository.findById(profileId)).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> parserProfileService.rollbackToVersion(profileId, 1))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.PARSER_PROFILE_NOT_FOUND));
        }

        @Test
        @DisplayName("should throw ParserProfileNotFound when profile belongs to a different tenant")
        void rollbackToVersion_DifferentTenant_Throws() {
            // Given
            Tenant differentTenant = TestDataFactory.createTenant("other-org", "other", "Other Tenant");
            LogService otherLogService = TestDataFactory.createLogService(differentTenant);
            ParserProfile profile = TestDataFactory.createParserProfile(otherLogService);
            UUID profileId = profile.getId();

            when(parserProfileRepository.findById(profileId)).thenReturn(Optional.of(profile));

            // When/Then
            assertThatThrownBy(() -> parserProfileService.rollbackToVersion(profileId, 1))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.PARSER_PROFILE_NOT_FOUND));
        }

        @Test
        @DisplayName("should throw ParserProfileVersionNotFound when target version does not exist in history")
        void rollbackToVersion_VersionNotFound_ThrowsParserProfileVersionNotFound() {
            // Given
            ParserProfile profile = TestDataFactory.createParserProfile(logService);
            UUID profileId = profile.getId();
            int nonExistentVersion = 99;

            when(parserProfileRepository.findById(profileId)).thenReturn(Optional.of(profile));
            when(parserProfileHistoryRepository.findByParserProfileAndVersion(profile, nonExistentVersion))
                    .thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> parserProfileService.rollbackToVersion(profileId, nonExistentVersion))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.PARSER_PROFILE_VERSION_NOT_FOUND));
        }
    }
}

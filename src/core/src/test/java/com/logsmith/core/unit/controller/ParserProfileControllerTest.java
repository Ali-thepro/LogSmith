package com.logsmith.core.unit.controller;

import com.logsmith.core.config.SecurityConfig;
import com.logsmith.core.controller.ParserProfileController;
import com.logsmith.core.dto.request.CreateParserProfileRequest;
import com.logsmith.core.dto.request.DetectFormatRequest;
import com.logsmith.core.dto.request.PreviewParserProfileRequest;
import com.logsmith.core.dto.request.UpdateParserProfileRequest;
import com.logsmith.core.dto.response.DetectionResultResponse;
import com.logsmith.core.dto.response.ParsedLogPreview;
import com.logsmith.core.dto.response.ParserProfileHistoryResponse;
import com.logsmith.core.dto.response.ParserProfileResponse;
import com.logsmith.core.dto.response.ParserTemplateResponse;
import com.logsmith.core.dto.response.PreviewParserProfileResponse;
import com.logsmith.core.entity.LogFormat;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.exception.GlobalExceptionHandler;
import com.logsmith.core.service.ParserProfileService;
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

@WebMvcTest(ParserProfileController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("ParserProfileController Tests")
class ParserProfileControllerTest extends BaseControllerTest {

    @MockitoBean
    private ParserProfileService parserProfileService;

    @Nested
    @DisplayName("POST /parser-profiles")
    class CreateProfileTests {

        @Test
        @DisplayName("should create parser profile and return 201")
        void createProfile_Success_Returns201() throws Exception {
            // Given
            UUID serviceId = UUID.randomUUID();
            CreateParserProfileRequest request = TestDataFactory.createCreateParserProfileRequest(serviceId);
            ParserProfileResponse response = ParserProfileResponse.builder()
                    .id(UUID.randomUUID())
                    .serviceId(serviceId)
                    .name(request.getName())
                    .description(request.getDescription())
                    .format(request.getFormat())
                    .timestampField(request.getTimestampField())
                    .timestampFormat(request.getTimestampFormat())
                    .version(1)
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();

            when(parserProfileService.createProfile(any(CreateParserProfileRequest.class))).thenReturn(response);

            // When/Then
            mockMvc.perform(post("/parser-profiles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").exists())
                    .andExpect(jsonPath("$.name").value(request.getName()))
                    .andExpect(jsonPath("$.serviceId").value(serviceId.toString()))
                    .andExpect(jsonPath("$.version").value(1));
        }

        @Test
        @DisplayName("should return 400 for missing name")
        void createProfile_MissingName_Returns400() throws Exception {
            // Given
            CreateParserProfileRequest request = CreateParserProfileRequest.builder()
                    .serviceId(UUID.randomUUID())
                    .name(null)
                    .format(LogFormat.JSON)
                    .timestampField("timestamp")
                    .timestampFormat("yyyy-MM-dd")
                    .build();

            // When/Then
            mockMvc.perform(post("/parser-profiles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors.name").exists());
        }

        @Test
        @DisplayName("should return 400 for missing serviceId")
        void createProfile_MissingServiceId_Returns400() throws Exception {
            // Given
            CreateParserProfileRequest request = CreateParserProfileRequest.builder()
                    .serviceId(null)
                    .name("My Profile")
                    .format(LogFormat.JSON)
                    .timestampField("timestamp")
                    .timestampFormat("yyyy-MM-dd")
                    .build();

            // When/Then
            mockMvc.perform(post("/parser-profiles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors.serviceId").exists());
        }

        @Test
        @DisplayName("should return 400 for missing timestampField")
        void createProfile_MissingTimestampField_Returns400() throws Exception {
            // Given
            CreateParserProfileRequest request = CreateParserProfileRequest.builder()
                    .serviceId(UUID.randomUUID())
                    .name("My Profile")
                    .format(LogFormat.JSON)
                    .timestampField(null)
                    .timestampFormat("yyyy-MM-dd")
                    .build();

            // When/Then
            mockMvc.perform(post("/parser-profiles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors.timestampField").exists());
        }

        @Test
        @DisplayName("should return 400 for missing format")
        void createProfile_MissingFormat_Returns400() throws Exception {
            // Given
            CreateParserProfileRequest request = CreateParserProfileRequest.builder()
                    .serviceId(UUID.randomUUID())
                    .name("My Profile")
                    .format(null)
                    .timestampField("timestamp")
                    .timestampFormat("yyyy-MM-dd")
                    .build();

            // When/Then
            mockMvc.perform(post("/parser-profiles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                    .andExpect(jsonPath("$.errors.format").exists());
        }

        @Test
        @DisplayName("should return 404 when referenced log service does not exist")
        void createProfile_ServiceNotFound_Returns404() throws Exception {
            // Given
            CreateParserProfileRequest request = TestDataFactory.createCreateParserProfileRequest();

            when(parserProfileService.createProfile(any(CreateParserProfileRequest.class)))
                    .thenThrow(new ApiException(ErrorCode.SERVICE_NOT_FOUND));

            // When/Then
            mockMvc.perform(post("/parser-profiles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("SERVICE_NOT_FOUND"));
        }

        @Test
        @DisplayName("should return 409 when a parser profile already exists for the service")
        void createProfile_ProfileAlreadyExists_Returns409() throws Exception {
            // Given
            CreateParserProfileRequest request = TestDataFactory.createCreateParserProfileRequest();

            when(parserProfileService.createProfile(any(CreateParserProfileRequest.class)))
                    .thenThrow(new ApiException(ErrorCode.PARSER_PROFILE_EXISTS));

            // When/Then
            mockMvc.perform(post("/parser-profiles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("PARSER_PROFILE_EXISTS"));
        }

        @Test
        @DisplayName("should return 400 for invalid JSON body")
        void createProfile_InvalidJson_Returns400() throws Exception {
            // Given
            String invalidJson = "not valid json";

            // When/Then
            mockMvc.perform(post("/parser-profiles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidJson))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
    }

    @Nested
    @DisplayName("GET /parser-profiles")
    class GetProfilesTests {

        @Test
        @DisplayName("should return list of parser profiles")
        void getProfiles_Success_Returns200() throws Exception {
            // Given
            UUID serviceId = UUID.randomUUID();
            List<ParserProfileResponse> profiles = List.of(
                    ParserProfileResponse.builder()
                            .id(UUID.randomUUID()).serviceId(serviceId)
                            .name("Profile A").format(LogFormat.JSON).version(1).build(),
                    ParserProfileResponse.builder()
                            .id(UUID.randomUUID()).serviceId(serviceId)
                            .name("Profile B").format(LogFormat.REGEX).version(2).build()
            );

            when(parserProfileService.getProfiles()).thenReturn(profiles);

            // When/Then
            mockMvc.perform(get("/parser-profiles"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$[0].name").value("Profile A"))
                    .andExpect(jsonPath("$[1].name").value("Profile B"));
        }

        @Test
        @DisplayName("should return empty list when no profiles exist")
        void getProfiles_Empty_Returns200() throws Exception {
            // Given
            when(parserProfileService.getProfiles()).thenReturn(List.of());

            // When/Then
            mockMvc.perform(get("/parser-profiles"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$").isEmpty());
        }
    }

    @Nested
    @DisplayName("GET /parser-profiles/{id}")
    class GetProfileByIdTests {

        @Test
        @DisplayName("should return parser profile by id")
        void getProfileById_Success_Returns200() throws Exception {
            // Given
            UUID profileId = UUID.randomUUID();
            ParserProfileResponse response = ParserProfileResponse.builder()
                    .id(profileId)
                    .serviceId(UUID.randomUUID())
                    .name("Test Profile")
                    .format(LogFormat.JSON)
                    .timestampField("timestamp")
                    .timestampFormat("yyyy-MM-dd")
                    .version(1)
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();

            when(parserProfileService.getProfileById(profileId)).thenReturn(response);

            // When/Then
            mockMvc.perform(get("/parser-profiles/{id}", profileId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(profileId.toString()))
                    .andExpect(jsonPath("$.name").value("Test Profile"));
        }

        @Test
        @DisplayName("should return 404 when profile not found or belongs to different tenant")
        void getProfileById_NotFound_Returns404() throws Exception {
            // Given
            UUID profileId = UUID.randomUUID();

            when(parserProfileService.getProfileById(profileId))
                    .thenThrow(new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND));

            // When/Then
            mockMvc.perform(get("/parser-profiles/{id}", profileId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PARSER_PROFILE_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("PUT /parser-profiles/{id}")
    class UpdateProfileTests {

        @Test
        @DisplayName("should update parser profile and return 200")
        void updateProfile_Success_Returns200() throws Exception {
            // Given
            UUID profileId = UUID.randomUUID();
            UpdateParserProfileRequest request = TestDataFactory.createUpdateParserProfileRequest();
            ParserProfileResponse response = ParserProfileResponse.builder()
                    .id(profileId)
                    .serviceId(UUID.randomUUID())
                    .name(request.getName())
                    .format(request.getFormat())
                    .timestampField(request.getTimestampField())
                    .timestampFormat(request.getTimestampFormat())
                    .version(2)
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();

            when(parserProfileService.updateProfile(eq(profileId), any(UpdateParserProfileRequest.class)))
                    .thenReturn(response);

            // When/Then
            mockMvc.perform(put("/parser-profiles/{id}", profileId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(profileId.toString()))
                    .andExpect(jsonPath("$.name").value(request.getName()))
                    .andExpect(jsonPath("$.version").value(2));
        }

        @Test
        @DisplayName("should return 404 when profile not found or belongs to different tenant")
        void updateProfile_NotFound_Returns404() throws Exception {
            // Given
            UUID profileId = UUID.randomUUID();
            UpdateParserProfileRequest request = TestDataFactory.createUpdateParserProfileRequest();

            when(parserProfileService.updateProfile(eq(profileId), any(UpdateParserProfileRequest.class)))
                    .thenThrow(new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND));

            // When/Then
            mockMvc.perform(put("/parser-profiles/{id}", profileId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PARSER_PROFILE_NOT_FOUND"));
        }

        @Test
        @DisplayName("should return 409 when new name conflicts with an existing profile")
        void updateProfile_NameConflict_Returns409() throws Exception {
            // Given
            UUID profileId = UUID.randomUUID();
            UpdateParserProfileRequest request = TestDataFactory.createUpdateParserProfileRequest();

            when(parserProfileService.updateProfile(eq(profileId), any(UpdateParserProfileRequest.class)))
                    .thenThrow(new ApiException(ErrorCode.PARSER_PROFILE_EXISTS));

            // When/Then
            mockMvc.perform(put("/parser-profiles/{id}", profileId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("PARSER_PROFILE_EXISTS"));
        }

        @Test
        @DisplayName("should return 400 for invalid JSON body")
        void updateProfile_InvalidJson_Returns400() throws Exception {
            // Given
            UUID profileId = UUID.randomUUID();
            String invalidJson = "not valid json";

            // When/Then
            mockMvc.perform(put("/parser-profiles/{id}", profileId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidJson))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
    }

    @Nested
    @DisplayName("DELETE /parser-profiles/{id}")
    class DeleteProfileTests {

        @Test
        @DisplayName("should delete parser profile and return 204")
        void deleteProfile_Success_Returns204() throws Exception {
            // Given
            UUID profileId = UUID.randomUUID();

            doNothing().when(parserProfileService).deleteProfile(profileId);

            // When/Then
            mockMvc.perform(delete("/parser-profiles/{id}", profileId))
                    .andExpect(status().isNoContent());

            verify(parserProfileService).deleteProfile(profileId);
        }

        @Test
        @DisplayName("should return 404 when profile not found or belongs to different tenant")
        void deleteProfile_NotFound_Returns404() throws Exception {
            // Given
            UUID profileId = UUID.randomUUID();

            doThrow(new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND))
                    .when(parserProfileService).deleteProfile(profileId);

            // When/Then
            mockMvc.perform(delete("/parser-profiles/{id}", profileId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PARSER_PROFILE_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("GET /parser-profiles/{id}/history")
    class GetProfileHistoryTests {

        @Test
        @DisplayName("should return history list ordered by version descending")
        void getProfileHistory_Success_Returns200() throws Exception {
            // Given
            UUID profileId = UUID.randomUUID();
            List<ParserProfileHistoryResponse> history = List.of(
                    ParserProfileHistoryResponse.builder()
                            .id(UUID.randomUUID()).parserProfileId(profileId)
                            .version(2).name("Test Profile").changedBy("user@example.com")
                            .createdAt(Instant.now()).build(),
                    ParserProfileHistoryResponse.builder()
                            .id(UUID.randomUUID()).parserProfileId(profileId)
                            .version(1).name("Test Profile").changedBy("user@example.com")
                            .createdAt(Instant.now()).build()
            );

            when(parserProfileService.getProfileHistory(profileId)).thenReturn(history);

            // When/Then
            mockMvc.perform(get("/parser-profiles/{id}/history", profileId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$[0].version").value(2))
                    .andExpect(jsonPath("$[1].version").value(1))
                    .andExpect(jsonPath("$[0].parserProfileId").value(profileId.toString()));
        }

        @Test
        @DisplayName("should return 404 when profile not found or belongs to different tenant")
        void getProfileHistory_NotFound_Returns404() throws Exception {
            // Given
            UUID profileId = UUID.randomUUID();

            when(parserProfileService.getProfileHistory(profileId))
                    .thenThrow(new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND));

            // When/Then
            mockMvc.perform(get("/parser-profiles/{id}/history", profileId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PARSER_PROFILE_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("POST /parser-profiles/{id}/rollback/{version}")
    class RollbackToVersionTests {

        @Test
        @DisplayName("should rollback to target version and return 200")
        void rollbackToVersion_Success_Returns200() throws Exception {
            // Given
            UUID profileId = UUID.randomUUID();
            int targetVersion = 1;
            ParserProfileResponse response = ParserProfileResponse.builder()
                    .id(profileId)
                    .serviceId(UUID.randomUUID())
                    .name("Test Profile")
                    .format(LogFormat.JSON)
                    .timestampField("timestamp")
                    .timestampFormat("yyyy-MM-dd")
                    .version(3)
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();

            when(parserProfileService.rollbackToVersion(profileId, targetVersion)).thenReturn(response);

            // When/Then
            mockMvc.perform(post("/parser-profiles/{id}/rollback/{version}", profileId, targetVersion))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(profileId.toString()))
                    .andExpect(jsonPath("$.version").value(3));
        }

        @Test
        @DisplayName("should return 404 when profile not found or belongs to different tenant")
        void rollbackToVersion_ProfileNotFound_Returns404() throws Exception {
            // Given
            UUID profileId = UUID.randomUUID();
            int targetVersion = 1;

            when(parserProfileService.rollbackToVersion(profileId, targetVersion))
                    .thenThrow(new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND));

            // When/Then
            mockMvc.perform(post("/parser-profiles/{id}/rollback/{version}", profileId, targetVersion))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PARSER_PROFILE_NOT_FOUND"));
        }

        @Test
        @DisplayName("should return 404 when the target version does not exist in history")
        void rollbackToVersion_VersionNotFound_Returns404() throws Exception {
            // Given
            UUID profileId = UUID.randomUUID();
            int targetVersion = 99;

            when(parserProfileService.rollbackToVersion(profileId, targetVersion))
                    .thenThrow(new ApiException(ErrorCode.PARSER_PROFILE_VERSION_NOT_FOUND));

            // When/Then
            mockMvc.perform(post("/parser-profiles/{id}/rollback/{version}", profileId, targetVersion))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PARSER_PROFILE_VERSION_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("POST /parser-profiles/preview")
    class PreviewTests {

        @Test
        @DisplayName("should return preview results for valid request")
        void preview_Success_Returns200() throws Exception {
            PreviewParserProfileRequest request = PreviewParserProfileRequest.builder()
                    .format(LogFormat.JSON)
                    .sampleLines(List.of("{\"level\":\"INFO\"}"))
                    .build();

            PreviewParserProfileResponse response = PreviewParserProfileResponse.builder()
                    .results(List.of(ParsedLogPreview.success(1, "{\"level\":\"INFO\"}", java.util.Map.of("level", "INFO"))))
                    .errors(List.of())
                    .successCount(1)
                    .failureCount(0)
                    .build();

            when(parserProfileService.previewProfile(any(PreviewParserProfileRequest.class)))
                    .thenReturn(response);

            mockMvc.perform(post("/parser-profiles/preview")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.successCount").value(1))
                    .andExpect(jsonPath("$.failureCount").value(0))
                    .andExpect(jsonPath("$.results[0].parsed.level").value("INFO"));
        }

        @Test
        @DisplayName("should return 400 for missing format")
        void preview_MissingFormat_Returns400() throws Exception {
            PreviewParserProfileRequest request = PreviewParserProfileRequest.builder()
                    .format(null)
                    .sampleLines(List.of("test"))
                    .build();

            mockMvc.perform(post("/parser-profiles/preview")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("should return 400 for empty sample lines")
        void preview_EmptySampleLines_Returns400() throws Exception {
            PreviewParserProfileRequest request = PreviewParserProfileRequest.builder()
                    .format(LogFormat.JSON)
                    .sampleLines(List.of())
                    .build();

            mockMvc.perform(post("/parser-profiles/preview")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("POST /parser-profiles/detect")
    class DetectTests {

        @Test
        @DisplayName("should return detection result for valid request")
        void detect_Success_Returns200() throws Exception {
            DetectFormatRequest request = DetectFormatRequest.builder()
                    .sampleLines(List.of("{\"level\":\"INFO\"}"))
                    .build();

            DetectionResultResponse response = DetectionResultResponse.builder()
                    .detectedFormat(LogFormat.JSON)
                    .confidence(1.0)
                    .suggestedTemplateId("json-structured")
                    .build();

            when(parserProfileService.detectFormat(any(DetectFormatRequest.class)))
                    .thenReturn(response);

            mockMvc.perform(post("/parser-profiles/detect")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.detectedFormat").value("JSON"))
                    .andExpect(jsonPath("$.confidence").value(1.0));
        }

        @Test
        @DisplayName("should return 400 for empty sample lines")
        void detect_EmptySampleLines_Returns400() throws Exception {
            DetectFormatRequest request = DetectFormatRequest.builder()
                    .sampleLines(List.of())
                    .build();

            mockMvc.perform(post("/parser-profiles/detect")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(jsonMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("GET /parser-profiles/templates")
    class TemplatesTests {

        @Test
        @DisplayName("should return list of templates")
        void getTemplates_Success_Returns200() throws Exception {
            List<ParserTemplateResponse> templates = List.of(
                    ParserTemplateResponse.builder()
                            .id("nginx-access").name("Nginx Access Log")
                            .category("WEB_SERVER").parserType(LogFormat.GROK)
                            .build(),
                    ParserTemplateResponse.builder()
                            .id("json-structured").name("JSON Structured Logging")
                            .category("APPLICATION").parserType(LogFormat.JSON)
                            .build()
            );

            when(parserProfileService.getTemplates()).thenReturn(templates);

            mockMvc.perform(get("/parser-profiles/templates"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$[0].id").value("nginx-access"))
                    .andExpect(jsonPath("$[1].id").value("json-structured"));
        }
    }

    @Nested
    @DisplayName("GET /parser-profiles/templates/{templateId}")
    class GetTemplateByIdTests {

        @Test
        @DisplayName("should return template by ID")
        void getTemplateById_Success_Returns200() throws Exception {
            ParserTemplateResponse response = ParserTemplateResponse.builder()
                    .id("nginx-access").name("Nginx Access Log")
                    .category("WEB_SERVER").parserType(LogFormat.GROK)
                    .pattern("%{COMBINEDAPACHELOG}")
                    .build();

            when(parserProfileService.getTemplateById("nginx-access")).thenReturn(response);

            mockMvc.perform(get("/parser-profiles/templates/{templateId}", "nginx-access"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value("nginx-access"))
                    .andExpect(jsonPath("$.name").value("Nginx Access Log"));
        }

        @Test
        @DisplayName("should return 404 for unknown template")
        void getTemplateById_NotFound_Returns404() throws Exception {
            when(parserProfileService.getTemplateById("nonexistent"))
                    .thenThrow(new ApiException(ErrorCode.TEMPLATE_NOT_FOUND));

            mockMvc.perform(get("/parser-profiles/templates/{templateId}", "nonexistent"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("TEMPLATE_NOT_FOUND"));
        }
    }
}

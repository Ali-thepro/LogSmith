package com.logsmith.core.service;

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
import com.logsmith.core.entity.LogService;
import com.logsmith.core.entity.ParserProfile;
import com.logsmith.core.entity.ParserProfileHistory;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.TimestampSource;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.parser.ParsingEngine;
import com.logsmith.core.parser.ParsingEngineFactory;
import com.logsmith.core.parser.TimestampValidator;
import com.logsmith.core.parser.detection.DetectionResult;
import com.logsmith.core.parser.detection.DetectionService;
import com.logsmith.core.parser.redaction.RedactionEngine;
import com.logsmith.core.parser.template.TemplateRegistry;
import com.logsmith.core.repository.LogServiceRepository;
import com.logsmith.core.repository.ParserProfileHistoryRepository;
import com.logsmith.core.repository.ParserProfileRepository;
import com.logsmith.core.repository.TenantRepository;
import com.logsmith.core.security.TenantContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParserProfileService {

    private final ParserProfileRepository parserProfileRepository;
    private final ParserProfileHistoryRepository parserProfileHistoryRepository;
    private final LogServiceRepository logServiceRepository;
    private final TenantService tenantService;
    private final ParsingEngineFactory parsingEngineFactory;
    private final RedactionEngine redactionEngine;
    private final DetectionService detectionService;
    private final TemplateRegistry templateRegistry;
    private final FieldExtractionService fieldExtractionService;



    @Transactional
    public ParserProfileResponse createProfile(CreateParserProfileRequest request) {

        Tenant tenant = tenantService.getCurrentTenantEntity();
        String currentUserEmail = TenantContextHolder.getEmail();

        // Get and validate log service belongs to current tenant
        LogService logService = logServiceRepository.findByIdAndTenant(request.getServiceId(), tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.SERVICE_NOT_FOUND));

        // Enforce at-most-one parser profile per log service
        if (parserProfileRepository.existsByLogService(logService)) {
            throw new ApiException(ErrorCode.PARSER_PROFILE_EXISTS);
        }
        TimestampSource tsSource = request.getTimestampSource() != null
                ? request.getTimestampSource() : TimestampSource.INGEST_TIME;
        validateTimestampSource(tsSource, request.getTimestampField(), request.getTimestampFormat());

        String extractedFields = fieldExtractionService.extractFields(request.getFormat(), request.getParsingRules());

        ParserProfile profile = ParserProfile.builder()
                .logService(logService)
                .name(request.getName())
                .description(request.getDescription())
                .parsingRules(request.getParsingRules())
                .format(request.getFormat())
                .timestampField(request.getTimestampField())
                .timestampFormat(request.getTimestampFormat())
                .timestampSource(tsSource)
                .sampleLogs(request.getSampleLogs())
                .redactionRules(request.getRedactionRules())
                .extractedFields(extractedFields)
                .build();

        profile = parserProfileRepository.save(profile);
        log.info("Created parser profile: {} for log service: {}", profile.getId(), logService.getId());


        ParserProfileHistory history = ParserProfileHistory.fromProfile(profile, currentUserEmail);
        parserProfileHistoryRepository.save(history);
        log.debug("Created initial history for parser profile: {} version: 1", profile.getId());

        return ParserProfileResponse.fromEntity(profile);
    }

    @Transactional(readOnly = true)
    public List<ParserProfileResponse> getProfiles() {
        Tenant tenant = tenantService.getCurrentTenantEntity();

        // Get all log services for tenant, then get all parser profiles for those log services
        return logServiceRepository.findByTenant(tenant).stream()
                .flatMap(logService -> parserProfileRepository.findByLogService(logService).stream())
                .map(ParserProfileResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ParserProfileResponse getProfileById(UUID profileId) {
        Tenant tenant = tenantService.getCurrentTenantEntity();

        // Find profile and verify it belongs to a log service owned by current tenant
        ParserProfile profile = parserProfileRepository.findById(profileId)
                .orElseThrow(() -> new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND));

        if (!profile.getLogService().getTenant().getId().equals(tenant.getId())) {
            throw new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND);
        }

        return ParserProfileResponse.fromEntity(profile);
    }

    @Transactional
    public ParserProfileResponse updateProfile(UUID profileId, UpdateParserProfileRequest request) {
        Tenant tenant = tenantService.getCurrentTenantEntity();
        String currentUserEmail = TenantContextHolder.getEmail();

        // Find profile and verify it belongs to a log service owned by current tenant
        ParserProfile profile = parserProfileRepository.findById(profileId)
                .orElseThrow(() -> new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND));

        if (!profile.getLogService().getTenant().getId().equals(tenant.getId())) {
            throw new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND);
        }

        if (request.getName() != null && !request.getName().equals(profile.getName())) {
            if (parserProfileRepository.existsByNameAndLogService(request.getName(), profile.getLogService())) {
                throw new ApiException(ErrorCode.PARSER_PROFILE_EXISTS);
            }
        }

        if (request.getName() != null) {
            profile.setName(request.getName());
        }
        if (request.getDescription() != null) {
            profile.setDescription(request.getDescription());
        }
        if (request.getParsingRules() != null) {
            profile.setParsingRules(request.getParsingRules());
        }
        if (request.getFormat() != null) {
            profile.setFormat(request.getFormat());
        }
        if (request.getTimestampField() != null) {
            profile.setTimestampField(request.getTimestampField());
        }
        if (request.getTimestampFormat() != null) {
            profile.setTimestampFormat(request.getTimestampFormat());
        }
        if (request.getTimestampSource() != null) {
            profile.setTimestampSource(request.getTimestampSource());
            validateTimestampSource(
                    request.getTimestampSource(),
                    request.getTimestampField() != null ? request.getTimestampField() : profile.getTimestampField(),
                    request.getTimestampFormat() != null ? request.getTimestampFormat() : profile.getTimestampFormat()
            );
        }
        if (request.getRedactionRules() != null) {
            profile.setRedactionRules(request.getRedactionRules());
        }
        if (request.getSampleLogs() != null) {
            profile.setSampleLogs(request.getSampleLogs());
        }

        if (request.getParsingRules() != null || request.getFormat() != null) {
            String extractedFields = fieldExtractionService.extractFields(profile.getFormat(), profile.getParsingRules());
            profile.setExtractedFields(extractedFields);
        }

        profile.setVersion(profile.getVersion() + 1);
        profile = parserProfileRepository.save(profile);
        log.info("Updated parser profile: {} to version: {}", profileId, profile.getVersion());


        ParserProfileHistory history = ParserProfileHistory.fromProfile(profile, currentUserEmail);
        parserProfileHistoryRepository.save(history);
        log.debug("Saved history for parser profile: {} version: {}", profileId, profile.getVersion());

        return ParserProfileResponse.fromEntity(profile);
    }

    @Transactional
    public void deleteProfile(UUID profileId) {
        Tenant tenant = tenantService.getCurrentTenantEntity();

        // Find profile and verify it belongs to a log service owned by current tenant
        ParserProfile profile = parserProfileRepository.findById(profileId)
                .orElseThrow(() -> new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND));

        if (!profile.getLogService().getTenant().getId().equals(tenant.getId())) {
            throw new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND);
        }

        parserProfileRepository.delete(profile);

        log.info("Deleted parser profile: {}", profileId);
    }

    @Transactional(readOnly = true)
    public List<ParserProfileHistoryResponse> getProfileHistory(UUID profileId) {
        Tenant tenant = tenantService.getCurrentTenantEntity();

        // Find profile and verify it belongs to a log service owned by current tenant
        ParserProfile profile = parserProfileRepository.findById(profileId)
                .orElseThrow(() -> new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND));

        if (!profile.getLogService().getTenant().getId().equals(tenant.getId())) {
            throw new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND);
        }

        return parserProfileHistoryRepository.findByParserProfileOrderByVersionDesc(profile)
                .stream()
                .map(ParserProfileHistoryResponse::fromEntity)
                .toList();
    }

    @Transactional
    public ParserProfileResponse rollbackToVersion(UUID profileId, Integer targetVersion) {
        Tenant tenant = tenantService.getCurrentTenantEntity();
        String currentUserEmail = TenantContextHolder.getEmail();

        // Find profile and verify it belongs to a log service owned by current tenant
        ParserProfile profile = parserProfileRepository.findById(profileId)
                .orElseThrow(() -> new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND));

        if (!profile.getLogService().getTenant().getId().equals(tenant.getId())) {
            throw new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND);
        }

        ParserProfileHistory targetHistory = parserProfileHistoryRepository
                .findByParserProfileAndVersion(profile, targetVersion)
                .orElseThrow(() -> new ApiException(ErrorCode.PARSER_PROFILE_VERSION_NOT_FOUND));

        profile.setName(targetHistory.getName());
        profile.setDescription(targetHistory.getDescription());
        profile.setParsingRules(targetHistory.getParsingRules());
        profile.setFormat(targetHistory.getFormat());
        profile.setTimestampField(targetHistory.getTimestampField());
        profile.setTimestampFormat(targetHistory.getTimestampFormat());
        profile.setTimestampSource(targetHistory.getTimestampSource() != null
                ? targetHistory.getTimestampSource() : TimestampSource.INGEST_TIME);
        profile.setSampleLogs(targetHistory.getSampleLogs());
        profile.setRedactionRules(targetHistory.getRedactionRules());
        profile.setExtractedFields(targetHistory.getExtractedFields());

        profile.setVersion(profile.getVersion() + 1);
        profile = parserProfileRepository.save(profile);
        log.info("Rolled back parser profile: {} to version: {} (now version: {})", profileId, targetVersion, profile.getVersion());

        ParserProfileHistory newHistory = ParserProfileHistory.fromProfile(profile, currentUserEmail);
        parserProfileHistoryRepository.save(newHistory);
        log.debug("Saved history for rolled back parser profile: {} version: {}", profileId, profile.getVersion());

        return ParserProfileResponse.fromEntity(profile);
    }

    public PreviewParserProfileResponse previewProfile(PreviewParserProfileRequest request) {
        ParsingEngine engine = parsingEngineFactory.getEngine(request.getFormat());
        List<ParsedLogPreview> results = engine.parseAll(request.getSampleLines(), request.getParsingRules());

        boolean hasRedaction = request.getRedactionRules() != null && !request.getRedactionRules().isBlank();
        TimestampSource tsSource = request.getTimestampSource() != null ? request.getTimestampSource() : TimestampSource.INGEST_TIME;
        boolean hasTimestamp = tsSource == TimestampSource.FIELD && request.getTimestampField() != null && !request.getTimestampField().isBlank();

        List<ParsedLogPreview> enriched = results.stream()
                .map(preview -> enrichPreview(preview, request, hasRedaction, hasTimestamp))
                .toList();

        return PreviewParserProfileResponse.fromResults(enriched);
    }

    private ParsedLogPreview enrichPreview(ParsedLogPreview preview, PreviewParserProfileRequest request,
                                           boolean hasRedaction, boolean hasTimestamp) {
        if (preview.getError() != null || preview.getParsed() == null) {
            return preview;
        }

        Map<String, Object> parsed = preview.getParsed();

        Map<String, Object> redacted = null;
        if (hasRedaction) {
            redacted = redactionEngine.applyRedaction(parsed, request.getRedactionRules());
        }

        String timestamp = null;
        boolean timestampValid = false;
        if (hasTimestamp) {
            Object tsValue = parsed.get(request.getTimestampField());
            if (tsValue != null) {
                timestamp = String.valueOf(tsValue);
                // If no format specified, just show the extracted value without validation
                String fmt = request.getTimestampFormat();
                timestampValid = (fmt == null || fmt.isBlank()) || TimestampValidator.isValid(timestamp, fmt);
            }
        }

        return ParsedLogPreview.builder()
                .lineNumber(preview.getLineNumber())
                .raw(preview.getRaw())
                .parsed(parsed)
                .redacted(redacted)
                .timestamp(timestamp)
                .timestampValid(timestampValid)
                .error(preview.getError())
                .build();
    }

    public DetectionResultResponse detectFormat(DetectFormatRequest request) {
        DetectionResult result = detectionService.detect(request.getSampleLines());
        return DetectionResultResponse.fromResult(result);
    }

    public List<ParserTemplateResponse> getTemplates() {
        return templateRegistry.getAllTemplates().stream()
                .map(ParserTemplateResponse::fromTemplate)
                .toList();
    }

    public ParserTemplateResponse getTemplateById(String templateId) {
        return templateRegistry.getTemplate(templateId)
                .map(ParserTemplateResponse::fromTemplate)
                .orElseThrow(() -> new ApiException(ErrorCode.TEMPLATE_NOT_FOUND));
    }

    private void validateTimestampSource(TimestampSource source, String field, String format) {
        if (source == TimestampSource.FIELD) {
            if (field == null || field.isBlank()) {
                throw new ApiException(ErrorCode.VALIDATION_ERROR,
                        "Timestamp field is required when timestamp source is FIELD");
            }
            if (format == null || format.isBlank()) {
                throw new ApiException(ErrorCode.VALIDATION_ERROR,
                        "Timestamp format is required when timestamp source is FIELD");
            }
        }
    }
}

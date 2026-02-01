package com.logsmith.core.service;

import com.logsmith.core.dto.request.CreateParserProfileRequest;
import com.logsmith.core.dto.request.UpdateParserProfileRequest;
import com.logsmith.core.dto.response.ParserProfileHistoryResponse;
import com.logsmith.core.dto.response.ParserProfileResponse;
import com.logsmith.core.entity.ParserProfile;
import com.logsmith.core.entity.ParserProfileHistory;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.ParserProfileHistoryRepository;
import com.logsmith.core.repository.ParserProfileRepository;
import com.logsmith.core.repository.TenantRepository;
import com.logsmith.core.security.TenantContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParserProfileService {

    private final ParserProfileRepository parserProfileRepository;
    private final ParserProfileHistoryRepository parserProfileHistoryRepository;
    private final TenantRepository tenantRepository;

    private Tenant getCurrentTenant() {
        String keycloakOrgId = TenantContextHolder.getTenantId();
        if (keycloakOrgId == null) {
            throw new ApiException(ErrorCode.TENANT_NOT_FOUND, "No tenant associated with current user");
        }
        return tenantRepository.findByKeycloakOrgId(keycloakOrgId)
                .orElseThrow(() -> new ApiException(ErrorCode.TENANT_NOT_FOUND));
    }

    @Transactional
    public ParserProfileResponse createProfile(CreateParserProfileRequest request) {
        Tenant tenant = getCurrentTenant();
        String currentUserEmail = TenantContextHolder.getEmail();

        if (parserProfileRepository.existsByNameAndTenant(request.getName(), tenant)) {
            throw new ApiException(ErrorCode.PARSER_PROFILE_EXISTS);
        }

        ParserProfile profile = ParserProfile.builder()
                .tenant(tenant)
                .name(request.getName())
                .description(request.getDescription())
                .parsingRules(request.getParsingRules())
                .format(request.getFormat())
                .timestampField(request.getTimestampField())
                .timestampFormat(request.getTimestampFormat())
                .sampleLogs(request.getSampleLogs())
                .formatDetails(request.getFormatDetails())
                .build();

        profile = parserProfileRepository.save(profile);
        log.info("Created parser profile: {} for tenant: {}", profile.getId(), tenant.getId());


        ParserProfileHistory history = ParserProfileHistory.fromProfile(profile, currentUserEmail);
        parserProfileHistoryRepository.save(history);
        log.debug("Created initial history for parser profile: {} version: 1", profile.getId());

        return ParserProfileResponse.fromEntity(profile);
    }

    @Transactional(readOnly = true)
    public List<ParserProfileResponse> getProfiles() {
        Tenant tenant = getCurrentTenant();

        return parserProfileRepository.findByTenant(tenant).stream()
                .map(ParserProfileResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ParserProfileResponse getProfileById(UUID profileId) {
        Tenant tenant = getCurrentTenant();

        ParserProfile profile = parserProfileRepository.findByIdAndTenant(profileId, tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND));

        return ParserProfileResponse.fromEntity(profile);
    }

    @Transactional
    public ParserProfileResponse updateProfile(UUID profileId, UpdateParserProfileRequest request) {
        Tenant tenant = getCurrentTenant();
        String currentUserEmail = TenantContextHolder.getEmail();

        ParserProfile profile = parserProfileRepository.findByIdAndTenant(profileId, tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND));

        if (request.getName() != null && !request.getName().equals(profile.getName())) {
            if (parserProfileRepository.existsByNameAndTenant(request.getName(), tenant)) {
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
        Tenant tenant = getCurrentTenant();

        ParserProfile profile = parserProfileRepository.findByIdAndTenant(profileId, tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND));

        parserProfileRepository.delete(profile);

        log.info("Deleted parser profile: {}", profileId);
    }

    @Transactional(readOnly = true)
    public List<ParserProfileHistoryResponse> getProfileHistory(UUID profileId) {
        Tenant tenant = getCurrentTenant();

        ParserProfile profile = parserProfileRepository.findByIdAndTenant(profileId, tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND));

        return parserProfileHistoryRepository.findByParserProfileOrderByVersionDesc(profile)
                .stream()
                .map(ParserProfileHistoryResponse::fromEntity)
                .toList();
    }

    @Transactional
    public ParserProfileResponse rollbackToVersion(UUID profileId, Integer targetVersion) {
        Tenant tenant = getCurrentTenant();
        String currentUserEmail = TenantContextHolder.getEmail();

        ParserProfile profile = parserProfileRepository.findByIdAndTenant(profileId, tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.PARSER_PROFILE_NOT_FOUND));

        ParserProfileHistory targetHistory = parserProfileHistoryRepository
                .findByParserProfileAndVersion(profile, targetVersion)
                .orElseThrow(() -> new ApiException(ErrorCode.PARSER_PROFILE_VERSION_NOT_FOUND));

        profile.setName(targetHistory.getName());
        profile.setDescription(targetHistory.getDescription());
        profile.setParsingRules(targetHistory.getParsingRules());
        profile.setFormat(targetHistory.getFormat());
        profile.setTimestampField(targetHistory.getTimestampField());
        profile.setTimestampFormat(targetHistory.getTimestampFormat());
        profile.setSampleLogs(targetHistory.getSampleLogs());
        profile.setFormatDetails(targetHistory.getFormatDetails());


        profile.setVersion(profile.getVersion() + 1);
        profile = parserProfileRepository.save(profile);
        log.info("Rolled back parser profile: {} to version: {} (now version: {})", profileId, targetVersion, profile.getVersion());

        ParserProfileHistory newHistory = ParserProfileHistory.fromProfile(profile, currentUserEmail);
        parserProfileHistoryRepository.save(newHistory);
        log.debug("Saved history for rolled back parser profile: {} version: {}", profileId, profile.getVersion());

        return ParserProfileResponse.fromEntity(profile);
    }
}

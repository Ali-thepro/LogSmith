package com.logsmith.core.controller;

import com.logsmith.core.dto.request.CreateParserProfileRequest;
import com.logsmith.core.dto.request.DetectFormatRequest;
import com.logsmith.core.dto.request.PreviewParserProfileRequest;
import com.logsmith.core.dto.request.UpdateParserProfileRequest;
import com.logsmith.core.dto.response.DetectionResultResponse;
import com.logsmith.core.dto.response.ParserProfileHistoryResponse;
import com.logsmith.core.dto.response.ParserProfileResponse;
import com.logsmith.core.dto.response.ParserTemplateResponse;
import com.logsmith.core.dto.response.PreviewParserProfileResponse;
import com.logsmith.core.service.ParserProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/parser-profiles")
@RequiredArgsConstructor
public class ParserProfileController {

    private final ParserProfileService parserProfileService;

    @PostMapping
    @PreAuthorize("@auth.hasPermission('parser:create')")
    public ResponseEntity<ParserProfileResponse> createProfile(
            @Valid @RequestBody CreateParserProfileRequest request) {
        log.debug("Creating parser profile: {}", request.getName());
        ParserProfileResponse response = parserProfileService.createProfile(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("@auth.hasPermission('parser:read')")
    public ResponseEntity<List<ParserProfileResponse>> getProfiles() {
        log.debug("Getting all parser profiles for current tenant");
        List<ParserProfileResponse> profiles = parserProfileService.getProfiles();
        return ResponseEntity.ok(profiles);
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("@auth.hasPermission('parser:read')")
    public ResponseEntity<List<ParserProfileHistoryResponse>> getProfileHistory(@PathVariable UUID id) {
        log.debug("Getting history for parser profile: {}", id);
        List<ParserProfileHistoryResponse> history = parserProfileService.getProfileHistory(id);
        return ResponseEntity.ok(history);
    }

    @PostMapping("/{id}/rollback/{version}")
    @PreAuthorize("@auth.hasPermission('parser:update')")
    public ResponseEntity<ParserProfileResponse> rollbackToVersion(
            @PathVariable UUID id,
            @PathVariable Integer version) {
        log.info("Rolling back parser profile: {} to version: {}", id, version);
        ParserProfileResponse response = parserProfileService.rollbackToVersion(id, version);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    @PreAuthorize("@auth.hasPermission('parser:read')")
    public ResponseEntity<ParserProfileResponse> getProfileById(@PathVariable UUID id) {
        log.debug("Getting parser profile: {}", id);
        ParserProfileResponse response = parserProfileService.getProfileById(id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@auth.hasPermission('parser:update')")
    public ResponseEntity<ParserProfileResponse> updateProfile(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateParserProfileRequest request) {
        log.debug("Updating parser profile: {}", id);
        ParserProfileResponse response = parserProfileService.updateProfile(id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@auth.hasPermission('parser:delete')")
    public ResponseEntity<Void> deleteProfile(@PathVariable UUID id) {
        log.info("Deleting parser profile: {}", id);
        parserProfileService.deleteProfile(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/preview")
    @PreAuthorize("@auth.hasPermission('parser:read')")
    public ResponseEntity<PreviewParserProfileResponse> previewProfile(
            @Valid @RequestBody PreviewParserProfileRequest request) {
        log.debug("Previewing parser profile with format: {}", request.getFormat());
        PreviewParserProfileResponse response = parserProfileService.previewProfile(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/detect")
    @PreAuthorize("@auth.hasPermission('parser:read')")
    public ResponseEntity<DetectionResultResponse> detectFormat(
            @Valid @RequestBody DetectFormatRequest request) {
        log.debug("Detecting format from {} sample lines", request.getSampleLines().size());
        DetectionResultResponse response = parserProfileService.detectFormat(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/templates")
    @PreAuthorize("@auth.hasPermission('parser:read')")
    public ResponseEntity<List<ParserTemplateResponse>> getTemplates() {
        log.debug("Getting all parser templates");
        List<ParserTemplateResponse> templates = parserProfileService.getTemplates();
        return ResponseEntity.ok(templates);
    }

    @GetMapping("/templates/{templateId}")
    @PreAuthorize("@auth.hasPermission('parser:read')")
    public ResponseEntity<ParserTemplateResponse> getTemplateById(@PathVariable String templateId) {
        log.debug("Getting parser template: {}", templateId);
        ParserTemplateResponse template = parserProfileService.getTemplateById(templateId);
        return ResponseEntity.ok(template);
    }
}

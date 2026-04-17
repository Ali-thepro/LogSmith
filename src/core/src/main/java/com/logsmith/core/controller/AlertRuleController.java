package com.logsmith.core.controller;

import com.logsmith.core.dto.QueryValidationResponse;
import com.logsmith.core.dto.ValidateQueryRequest;
import com.logsmith.core.dto.request.CreateAlertRuleRequest;
import com.logsmith.core.dto.request.UpdateAlertRuleRequest;
import com.logsmith.core.dto.request.UpdateAlertStatusRequest;
import com.logsmith.core.dto.response.AlertFireStatsResponse;
import com.logsmith.core.dto.response.AlertFireSummaryResponse;
import com.logsmith.core.dto.response.AlertRuleFireResponse;
import com.logsmith.core.dto.response.AlertRuleResponse;
import com.logsmith.core.dto.response.RecentAlertFireResponse;
import com.logsmith.core.service.AlertRuleService;
import com.logsmith.core.service.QueryValidationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/alert-rules")
@RequiredArgsConstructor
public class AlertRuleController {

    private final AlertRuleService alertRuleService;
    private final QueryValidationService queryValidationService;

    @PostMapping
    @PreAuthorize("@auth.hasPermission('alert:create')")
    public ResponseEntity<AlertRuleResponse> createAlertRule(
            @Valid @RequestBody CreateAlertRuleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(alertRuleService.createAlertRule(request));
    }

    @GetMapping
    @PreAuthorize("@auth.hasPermission('alert:read')")
    public ResponseEntity<Page<AlertRuleResponse>> getAlertRules(
            @PageableDefault(size = 20, sort = "createdAt",
                    direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(alertRuleService.getAlertRules(pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("@auth.hasPermission('alert:read')")
    public ResponseEntity<AlertRuleResponse> getAlertRule(@PathVariable UUID id) {
        return ResponseEntity.ok(alertRuleService.getAlertRuleById(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@auth.hasPermission('alert:update')")
    public ResponseEntity<AlertRuleResponse> updateAlertRule(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateAlertRuleRequest request) {
        return ResponseEntity.ok(alertRuleService.updateAlertRule(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@auth.hasPermission('alert:delete')")
    public ResponseEntity<Void> deleteAlertRule(@PathVariable UUID id) {
        alertRuleService.deleteAlertRule(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("@auth.hasPermission('alert:update')")
    public ResponseEntity<AlertRuleResponse> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateAlertStatusRequest request) {
        return ResponseEntity.ok(alertRuleService.updateStatus(id, request));
    }

    @GetMapping("/{id}/history")
    @PreAuthorize("@auth.hasPermission('alert:read')")
    public ResponseEntity<Page<AlertRuleFireResponse>> getHistory(
            @PathVariable UUID id,
            @PageableDefault(size = 20, sort = "firedAt",
                    direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(alertRuleService.getAlertRuleHistory(id, pageable));
    }

    @PostMapping("/validate-query")
    public ResponseEntity<QueryValidationResponse> validateQuery(
            @RequestBody @Valid ValidateQueryRequest request) {
        QueryValidationResponse result = queryValidationService.validate(request.query());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/fires/recent")
    @PreAuthorize("@auth.hasPermission('alert:read')")
    public ResponseEntity<List<RecentAlertFireResponse>> getRecentFires(
            @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(alertRuleService.getRecentFires(limit));
    }

    @GetMapping("/fires/summary")
    @PreAuthorize("@auth.hasPermission('alert:read')")
    public ResponseEntity<AlertFireSummaryResponse> getFireSummary() {
        return ResponseEntity.ok(alertRuleService.getFireSummary());
    }

    @GetMapping("/{id}/fires/stats")
    @PreAuthorize("@auth.hasPermission('alert:read')")
    public ResponseEntity<AlertFireStatsResponse> getRuleFireStats(@PathVariable UUID id) {
        return ResponseEntity.ok(alertRuleService.getRuleFireStats(id));
    }
}

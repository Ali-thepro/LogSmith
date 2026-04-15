package com.logsmith.search.controller;

import com.logsmith.search.dto.response.DashboardVolumeResponse;
import com.logsmith.search.dto.response.ServicesSummaryResponse;
import com.logsmith.search.service.DashboardAggregationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints backing the cross-service dashboard. All queries roll up over
 * {@code logs-{tenantId}--*}.
 */
@RestController
@RequestMapping("/search/aggregations/dashboard")
@RequiredArgsConstructor
public class DashboardAggregationController {

    private final DashboardAggregationService dashboardAggregationService;

    @GetMapping("/volume")
    @PreAuthorize("@auth.hasPermission('log:read')")
    public ResponseEntity<DashboardVolumeResponse> volume(
            @RequestParam(defaultValue = "1h") String interval) throws Exception {
        return ResponseEntity.ok(dashboardAggregationService.volume(interval));
    }

    @GetMapping("/services-summary")
    @PreAuthorize("@auth.hasPermission('log:read')")
    public ResponseEntity<ServicesSummaryResponse> servicesSummary() throws Exception {
        return ResponseEntity.ok(dashboardAggregationService.servicesSummary());
    }
}

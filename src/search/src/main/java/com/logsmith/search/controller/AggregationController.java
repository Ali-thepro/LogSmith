package com.logsmith.search.controller;

import com.logsmith.search.dto.request.AggregationRequest;
import com.logsmith.search.dto.response.*;
import com.logsmith.search.service.AggregationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/search/aggregations")
@RequiredArgsConstructor
public class AggregationController {

    private final AggregationService aggregationService;

    @PostMapping("/histogram")
    @PreAuthorize("@auth.hasPermission('log:read')")
    public ResponseEntity<HistogramResponse> histogram(
            @Valid @RequestBody AggregationRequest request,
            @RequestParam(defaultValue = "5m") String interval) throws Exception {
        return ResponseEntity.ok(aggregationService.histogram(request, interval));
    }

    @PostMapping("/level-histogram")
    @PreAuthorize("@auth.hasPermission('log:read')")
    public ResponseEntity<LevelHistogramResponse> levelHistogram(
            @Valid @RequestBody AggregationRequest request,
            @RequestParam(defaultValue = "5m") String interval) throws Exception {
        return ResponseEntity.ok(aggregationService.levelHistogram(request, interval));
    }

    @PostMapping("/level-distribution")
    @PreAuthorize("@auth.hasPermission('log:read')")
    public ResponseEntity<LevelDistributionResponse> levelDistribution(
            @Valid @RequestBody AggregationRequest request) throws Exception {
        return ResponseEntity.ok(aggregationService.levelDistribution(request));
    }

    @PostMapping("/top-values")
    @PreAuthorize("@auth.hasPermission('log:read')")
    public ResponseEntity<TopValuesResponse> topValues(
            @Valid @RequestBody AggregationRequest request,
            @RequestParam String field,
            @RequestParam(defaultValue = "10") int size) throws Exception {
        return ResponseEntity.ok(aggregationService.topValues(request, field, size));
    }

    @PostMapping("/percentiles")
    @PreAuthorize("@auth.hasPermission('log:read')")
    public ResponseEntity<PercentilesResponse> percentiles(
            @Valid @RequestBody AggregationRequest request,
            @RequestParam String field) throws Exception {
        return ResponseEntity.ok(aggregationService.percentiles(request, field));
    }

    @PostMapping("/cardinality")
    @PreAuthorize("@auth.hasPermission('log:read')")
    public ResponseEntity<CardinalityResponse> cardinality(
            @Valid @RequestBody AggregationRequest request,
            @RequestParam String field) throws Exception {
        return ResponseEntity.ok(aggregationService.cardinality(request, field));
    }

    @PostMapping("/stats")
    @PreAuthorize("@auth.hasPermission('log:read')")
    public ResponseEntity<StatsResponse> stats(
            @Valid @RequestBody AggregationRequest request,
            @RequestParam String field) throws Exception {
        return ResponseEntity.ok(aggregationService.stats(request, field));
    }

    @PostMapping("/multi-term")
    @PreAuthorize("@auth.hasPermission('log:read')")
    public ResponseEntity<MultiTermResponse> multiTerm(
            @Valid @RequestBody AggregationRequest request,
            @RequestParam String groupBy,
            @RequestParam String subGroupBy) throws Exception {
        return ResponseEntity.ok(aggregationService.multiTerm(request, groupBy, subGroupBy));
    }
}

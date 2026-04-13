package com.logsmith.search.dto.request;

import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.Map;

public record AggregationRequest(
        @NotBlank String serviceId,
        String query,
        Instant from,
        Instant to,
        String level,
        Map<String, String> fieldFilters
) {}

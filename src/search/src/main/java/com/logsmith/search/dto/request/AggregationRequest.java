package com.logsmith.search.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AggregationRequest(
        @NotNull UUID serviceId,
        String query,
        Instant from,
        Instant to,
        String level,
        Map<String, String> fieldFilters
) {}

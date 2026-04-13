package com.logsmith.search.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record LogSearchRequest(
        @NotBlank String serviceId,
        String query,
        Instant from,
        Instant to,
        String level,
        Map<String, String> fieldFilters,
        List<Object> searchAfter,
        Integer size,
        String sortField,
        String sortOrder
) {}

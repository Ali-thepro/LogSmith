package com.logsmith.search.livetail.dto;

import java.util.List;

public record LiveTailRequest(
        String serviceId,
        String query,
        List<String> levels,
        List<FieldFilter> fieldFilters
) {
}

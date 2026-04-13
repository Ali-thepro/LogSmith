package com.logsmith.search.dto.livetail;

import java.util.List;

public record LiveTailRequest(
        String serviceId,
        String query,
        List<String> levels,
        List<FieldFilter> fieldFilters
) {
}

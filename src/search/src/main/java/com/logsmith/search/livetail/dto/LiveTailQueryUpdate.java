package com.logsmith.search.livetail.dto;

import java.util.List;

public record LiveTailQueryUpdate(
        String query,
        List<String> levels,
        List<FieldFilter> fieldFilters
) {
}

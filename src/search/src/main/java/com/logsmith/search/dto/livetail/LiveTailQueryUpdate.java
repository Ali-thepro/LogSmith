package com.logsmith.search.dto.livetail;

import java.util.List;

public record LiveTailQueryUpdate(
        String query,
        List<String> levels,
        List<FieldFilter> fieldFilters
) {
}

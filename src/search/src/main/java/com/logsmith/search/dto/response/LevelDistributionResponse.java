package com.logsmith.search.dto.response;

import java.util.Map;

public record LevelDistributionResponse(Map<String, Long> levels, long totalCount) {}

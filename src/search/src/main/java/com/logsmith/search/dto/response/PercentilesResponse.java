package com.logsmith.search.dto.response;

import java.util.Map;

public record PercentilesResponse(String field, Map<String, Double> percentiles) {}

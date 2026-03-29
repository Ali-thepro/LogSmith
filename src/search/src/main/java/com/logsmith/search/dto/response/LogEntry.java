package com.logsmith.search.dto.response;

import java.time.Instant;
import java.util.Map;

public record LogEntry(
        String id,
        Instant timestamp,
        String level,
        String message,
        String raw,
        Map<String, Object> fields
) {}

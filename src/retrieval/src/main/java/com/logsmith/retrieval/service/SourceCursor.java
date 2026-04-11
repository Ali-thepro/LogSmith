package com.logsmith.retrieval.service;

import java.time.Instant;

public record SourceCursor(String objectKey, long lineNo, Instant updatedAt) {
}

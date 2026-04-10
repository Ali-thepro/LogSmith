package com.logsmith.retrieval.service;

import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class SourceCursorCodec {

    private final ObjectMapper objectMapper;

    public SourceCursorCodec(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String toJson(SourceCursor cursor) {
        try {
            return objectMapper.writeValueAsString(cursor);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to encode source cursor", e);
        }
    }

    public SourceCursor fromJson(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(value, SourceCursor.class);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to decode source cursor", e);
        }
    }
}

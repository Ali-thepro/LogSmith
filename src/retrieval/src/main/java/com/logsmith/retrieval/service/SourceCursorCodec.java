package com.logsmith.retrieval.service;

import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class SourceCursorCodec {

    private final JsonMapper jsonMapper;

    public SourceCursorCodec(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public String toJson(SourceCursor cursor) {
        try {
            return jsonMapper.writeValueAsString(cursor);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to encode source cursor", e);
        }
    }

    public SourceCursor fromJson(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return jsonMapper.readValue(value, SourceCursor.class);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to decode source cursor", e);
        }
    }
}

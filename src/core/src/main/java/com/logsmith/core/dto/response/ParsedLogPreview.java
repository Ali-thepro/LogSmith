package com.logsmith.core.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ParsedLogPreview {

    private String raw;
    private Map<String, Object> parsed;
    private String error;

    public static ParsedLogPreview fromLog(String log) {
        return ParsedLogPreview.builder()
                .raw(log)
                .parsed(new HashMap<>())
                .error(null)
                .build();
    }
}
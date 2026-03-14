package com.logsmith.core.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ParsedLogPreview {

    private int lineNumber;
    private String raw;
    private Map<String, Object> parsed;
    private Map<String, Object> redacted;
    private String timestamp;
    private boolean timestampValid;
    private String error;

    public static ParsedLogPreview success(int lineNumber, String raw, Map<String, Object> parsed) {
        return ParsedLogPreview.builder()
                .lineNumber(lineNumber)
                .raw(raw)
                .parsed(parsed)
                .timestampValid(false)
                .build();
    }

    public static ParsedLogPreview failure(int lineNumber, String raw, String error) {
        return ParsedLogPreview.builder()
                .lineNumber(lineNumber)
                .raw(raw)
                .error(error)
                .timestampValid(false)
                .build();
    }
}

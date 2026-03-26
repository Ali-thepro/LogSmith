package com.logsmith.core.parser.template;

import com.logsmith.parser.model.LogFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParserTemplate {

    private String id;
    private String name;
    private String category;
    private LogFormat parserType;
    private String pattern;
    private List<String> sampleLogs;
    private Map<String, FieldInfo> expectedFields;
    private String suggestedTimestampField;
    private String suggestedTimestampFormat;
    private List<String> detectionPatterns;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FieldInfo {
        private String type;
        private String sample;
        private String description;
    }
}

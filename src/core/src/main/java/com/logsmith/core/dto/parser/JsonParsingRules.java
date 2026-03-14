package com.logsmith.core.dto.parser;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JsonParsingRules {

    private List<JsonFieldMapping> fields;

    @Builder.Default
    private int flattenDepth = 0;

    @Builder.Default
    private boolean dropUnmapped = false;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class JsonFieldMapping {
        private String sourcePath;
        private FieldMapping.FieldAction action;
        private String rename;
    }
}

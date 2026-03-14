package com.logsmith.core.dto.parser;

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
public class GrokParsingRules {

    private String pattern;
    private Map<String, String> customPatterns;
    private String templateId;
    private List<FieldMapping> fieldMappings;
}

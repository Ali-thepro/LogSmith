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
public class RegexParsingRules {

    private String pattern;
    private List<String> flags;
    private List<FieldMapping> fieldMappings;
}

package com.logsmith.core.dto.response;

import com.logsmith.parser.model.LogFormat;
import com.logsmith.core.parser.template.ParserTemplate;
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
public class ParserTemplateResponse {

    private String id;
    private String name;
    private String category;
    private LogFormat parserType;
    private String pattern;
    private List<String> sampleLogs;
    private Map<String, ParserTemplate.FieldInfo> expectedFields;
    private String suggestedTimestampField;
    private String suggestedTimestampFormat;

    public static ParserTemplateResponse fromTemplate(ParserTemplate template) {
        return ParserTemplateResponse.builder()
                .id(template.getId())
                .name(template.getName())
                .category(template.getCategory())
                .parserType(template.getParserType())
                .pattern(template.getPattern())
                .sampleLogs(template.getSampleLogs())
                .expectedFields(template.getExpectedFields())
                .suggestedTimestampField(template.getSuggestedTimestampField())
                .suggestedTimestampFormat(template.getSuggestedTimestampFormat())
                .build();
    }
}

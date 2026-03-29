package com.logsmith.core.parser.detection;

import com.logsmith.parser.model.LogFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DetectionResult {

    private LogFormat detectedFormat;
    private double confidence;
    private String suggestedTemplateId;
    private String suggestedTemplateName;
    private Map<String, Object> fieldTree;
    private String suggestedPattern;
    private String suggestedTimestampField;
    private String suggestedTimestampFormat;
}

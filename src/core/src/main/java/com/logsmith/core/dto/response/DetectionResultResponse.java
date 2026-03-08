package com.logsmith.core.dto.response;

import com.logsmith.core.entity.LogFormat;
import com.logsmith.core.parser.detection.DetectionResult;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DetectionResultResponse {

    private LogFormat detectedFormat;
    private double confidence;
    private String suggestedTemplateId;
    private String suggestedTemplateName;
    private Map<String, Object> fieldTree;
    private String suggestedPattern;
    private String suggestedTimestampField;
    private String suggestedTimestampFormat;
    private List<Map<String, Object>> suggestedRedactions;

    public static DetectionResultResponse fromResult(DetectionResult result) {
        return DetectionResultResponse.builder()
                .detectedFormat(result.getDetectedFormat())
                .confidence(result.getConfidence())
                .suggestedTemplateId(result.getSuggestedTemplateId())
                .suggestedTemplateName(result.getSuggestedTemplateName())
                .fieldTree(result.getFieldTree())
                .suggestedPattern(result.getSuggestedPattern())
                .suggestedTimestampField(result.getSuggestedTimestampField())
                .suggestedTimestampFormat(result.getSuggestedTimestampFormat())
                .suggestedRedactions(Collections.emptyList())
                .build();
    }
}

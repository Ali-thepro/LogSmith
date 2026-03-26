package com.logsmith.core.dto.response;

import com.logsmith.parser.model.LogFormat;
import com.logsmith.core.parser.detection.DetectionResult;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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
                .build();
    }
}

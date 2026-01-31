package com.logsmith.core.dto.request;

import com.logsmith.core.entity.LogFormat;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PreviewParserProfileRequest {
    private UUID profileId;
    private String parsingRules;
    private LogFormat format;
    private String timestampField;
    private String timestampFormat;
    private String formatDetails;
    @NotBlank
    private String sampleLogs;
}

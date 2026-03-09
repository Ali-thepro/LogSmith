package com.logsmith.core.dto.request;

import lombok.AllArgsConstructor;
import com.logsmith.core.entity.LogFormat;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateParserProfileRequest {

    private String name;

    private String description;

    private String parsingRules;

    private String timestampField;

    private String timestampFormat;

    private LogFormat format;

    private String redactionRules;

    private String sampleLogs;
}

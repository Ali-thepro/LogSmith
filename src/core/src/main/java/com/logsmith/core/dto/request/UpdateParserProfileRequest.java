package com.logsmith.core.dto.request;

import lombok.AllArgsConstructor;
import com.logsmith.parser.model.LogFormat;
import com.logsmith.parser.model.TimestampSource;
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

    private TimestampSource timestampSource;

    private LogFormat format;

    private String redactionRules;

    private String sampleLogs;
}

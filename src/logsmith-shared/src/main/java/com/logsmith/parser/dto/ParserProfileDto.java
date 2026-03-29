package com.logsmith.parser.dto;

import com.logsmith.parser.model.LogFormat;
import com.logsmith.parser.model.TimestampSource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParserProfileDto {
    private UUID id;
    private UUID serviceId;
    private String parsingRules;
    private LogFormat format;
    private String timestampField;
    private String timestampFormat;
    private TimestampSource timestampSource;
    private String redactionRules;
    private Integer version;
}

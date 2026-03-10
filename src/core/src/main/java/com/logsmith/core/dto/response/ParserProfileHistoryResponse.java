package com.logsmith.core.dto.response;

import com.logsmith.core.entity.LogFormat;
import com.logsmith.core.entity.ParserProfileHistory;
import com.logsmith.core.entity.TimestampSource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParserProfileHistoryResponse {

    private UUID id;
    private UUID parserProfileId;
    private Integer version;
    private String name;
    private String description;
    private String parsingRules;
    private LogFormat format;
    private String timestampField;
    private String timestampFormat;
    private TimestampSource timestampSource;
    private String sampleLogs;
    private String redactionRules;
    private String changedBy;
    private Instant createdAt;

    public static ParserProfileHistoryResponse fromEntity(ParserProfileHistory history) {
        return ParserProfileHistoryResponse.builder()
                .id(history.getId())
                .parserProfileId(history.getParserProfile().getId())
                .version(history.getVersion())
                .name(history.getName())
                .description(history.getDescription())
                .parsingRules(history.getParsingRules())
                .format(history.getFormat())
                .timestampField(history.getTimestampField())
                .timestampFormat(history.getTimestampFormat())
                .timestampSource(history.getTimestampSource())
                .sampleLogs(history.getSampleLogs())
                .redactionRules(history.getRedactionRules())
                .changedBy(history.getChangedBy())
                .createdAt(history.getCreatedAt())
                .build();
    }
}



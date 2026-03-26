package com.logsmith.core.dto.response;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.logsmith.core.entity.ParserProfileHistory;
import com.logsmith.parser.model.LogFormat;
import com.logsmith.parser.model.TimestampSource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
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
    private List<String> extractedFields;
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
                .extractedFields(history.getExtractedFields() != null
                        ? parseJsonArray(history.getExtractedFields())
                        : List.of())
                .createdAt(history.getCreatedAt())
                .build();
    }

    private static List<String> parseJsonArray(String json) {
        try {
            return new JsonMapper().readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }
}



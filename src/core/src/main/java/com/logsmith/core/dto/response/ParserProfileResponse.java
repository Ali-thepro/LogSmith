package com.logsmith.core.dto.response;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.logsmith.core.entity.ParserProfile;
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
public class ParserProfileResponse {

    private UUID id;
    private UUID serviceId;
    private String name;
    private String description;
    private String parsingRules;
    private LogFormat format;
    private String timestampField;
    private String timestampFormat;
    private TimestampSource timestampSource;
    private String sampleLogs;
    private String redactionRules;
    private Integer version;
    private List<String> extractedFields;
    private Instant createdAt;
    private Instant updatedAt;

    public static ParserProfileResponse fromEntity(ParserProfile profile) {
        return ParserProfileResponse.builder()
                .id(profile.getId())
                .serviceId(profile.getLogService().getId())
                .name(profile.getName())
                .description(profile.getDescription())
                .parsingRules(profile.getParsingRules())
                .format(profile.getFormat())
                .timestampField(profile.getTimestampField())
                .timestampFormat(profile.getTimestampFormat())
                .timestampSource(profile.getTimestampSource())
                .sampleLogs(profile.getSampleLogs())
                .redactionRules(profile.getRedactionRules())
                .version(profile.getVersion())
                .extractedFields(profile.getExtractedFields() != null
                        ? parseJsonArray(profile.getExtractedFields())
                        : List.of())
                .createdAt(profile.getCreatedAt())
                .updatedAt(profile.getUpdatedAt())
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

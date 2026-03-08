package com.logsmith.core.dto.response;

import com.logsmith.core.entity.LogFormat;
import com.logsmith.core.entity.ParserProfile;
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
public class ParserProfileResponse {

    private UUID id;
    private UUID serviceId;
    private String name;
    private String description;
    private String parsingRules;
    private LogFormat format;
    private String timestampField;
    private String timestampFormat;
    private String sampleLogs;
    private String formatDetails;
    private String redactionRules;
    private Integer version;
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
                .sampleLogs(profile.getSampleLogs())
                .formatDetails(profile.getFormatDetails())
                .redactionRules(profile.getRedactionRules())
                .version(profile.getVersion())
                .createdAt(profile.getCreatedAt())
                .updatedAt(profile.getUpdatedAt())
                .build();
    }
}

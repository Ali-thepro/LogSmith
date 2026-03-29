package com.logsmith.core.entity;

import com.logsmith.parser.model.LogFormat;
import com.logsmith.parser.model.TimestampSource;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "parser_profile_history")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParserProfileHistory extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parser_profile_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private ParserProfile parserProfile;

    @Column(nullable = false)
    private Integer version;

    @Column(nullable = false)
    private String name;

    @Column
    private String description;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "parsing_rules", columnDefinition = "jsonb")
    private String parsingRules;

    @Enumerated(EnumType.STRING)
    @Column(name = "format")
    private LogFormat format;

    @Column(name = "timestamp_field")
    private String timestampField;

    @Column(name = "timestamp_format")
    private String timestampFormat;

    @Enumerated(EnumType.STRING)
    @Column(name = "timestamp_source")
    private TimestampSource timestampSource;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "sample_logs", columnDefinition = "jsonb")
    private String sampleLogs;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "redaction_rules", columnDefinition = "jsonb")
    private String redactionRules;

    @Column(name = "changed_by")
    private String changedBy;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "extracted_fields", columnDefinition = "jsonb")
    private String extractedFields;

    public static ParserProfileHistory fromProfile(ParserProfile profile, String changedBy) {
        return ParserProfileHistory.builder()
                .parserProfile(profile)
                .version(profile.getVersion())
                .name(profile.getName())
                .description(profile.getDescription())
                .parsingRules(profile.getParsingRules())
                .format(profile.getFormat())
                .timestampField(profile.getTimestampField())
                .timestampFormat(profile.getTimestampFormat())
                .timestampSource(profile.getTimestampSource())
                .sampleLogs(profile.getSampleLogs())
                .redactionRules(profile.getRedactionRules())
                .extractedFields(profile.getExtractedFields())
                .changedBy(changedBy)
                .build();
    }
}

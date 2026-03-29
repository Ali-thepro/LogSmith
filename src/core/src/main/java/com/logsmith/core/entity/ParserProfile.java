package com.logsmith.core.entity;

import com.logsmith.parser.model.LogFormat;
import com.logsmith.parser.model.TimestampSource;
import jakarta.persistence.*;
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
@Table(name = "parser_profiles")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParserProfile extends BaseEntity {
    //https://www.baeldung.com/hibernate-lazy-eager-loading
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "service_id", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private LogService logService;

    @Column(nullable = false)
    private String name;

    @Column
    private String description;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "parsing_rules", columnDefinition = "jsonb")
    private String parsingRules;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "format", nullable = false)
    private LogFormat format;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "sample_logs", columnDefinition = "jsonb")
    private String sampleLogs;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "redaction_rules", columnDefinition = "jsonb")
    private String redactionRules;

    @Column(nullable = false)
    @Builder.Default
    private Integer version = 1;

    @Column(name = "timestamp_field")
    private String timestampField;

    @Column(name = "timestamp_format")
    private String timestampFormat;

    @Enumerated(EnumType.STRING)
    @Column(name = "timestamp_source", nullable = false)
    @Builder.Default
    private TimestampSource timestampSource = TimestampSource.INGEST_TIME;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "extracted_fields", columnDefinition = "jsonb")
    private String extractedFields;

}

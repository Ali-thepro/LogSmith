package com.logsmith.core.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class CreateParserProfileRequest {

    @NotNull(message = "Service ID is required")
    private UUID serviceId;

    @NotBlank(message = "Name is required")
    private String name;

    private String description;

    private String parsingRules;

    private String sampleLogs;

    private String timestampField;

    private String timestampFormat;

    @Builder.Default
    private TimestampSource timestampSource = TimestampSource.INGEST_TIME;

    @NotNull(message = "Format is required")
    private LogFormat format;

    private String redactionRules;
}

package com.logsmith.core.dto.request;

import com.logsmith.parser.model.LogFormat;
import com.logsmith.parser.model.TimestampSource;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PreviewParserProfileRequest {

    @NotNull(message = "Format is required")
    private LogFormat format;

    private String parsingRules;

    private String redactionRules;

    private String timestampField;

    private String timestampFormat;

    @Builder.Default
    private TimestampSource timestampSource = TimestampSource.INGEST_TIME;

    @NotEmpty(message = "Sample lines are required")
    @Size(max = 50, message = "Maximum 50 sample lines allowed")
    private List<String> sampleLines;
}

package com.logsmith.core.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.logsmith.core.entity.LogFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateParserProfileRequest {

    @NotBlank(message = "Name is required")
    private String name;

    private String description;

    private String parsingRules;

    private String sampleLogs;

    @NotBlank(message = "Timestamp field is required")
    private String timestampField;

    @NotBlank(message = "Timestamp format is required")
    private String timestampFormat;

    @NotNull(message = "Format is required")
    private LogFormat format;

    private String formatDetails;
}

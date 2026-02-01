package com.logsmith.core.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PreviewParserProfileResponse {

    private boolean success;

    private List<ParsedLogPreview> results;

    private List<String> errors;

    public static PreviewParserProfileResponse fromResults(List<ParsedLogPreview> results, List<String> errors) {
        return PreviewParserProfileResponse.builder()
                .success(errors.isEmpty())
                .results(results)
                .errors(errors)
                .build();
    }
}


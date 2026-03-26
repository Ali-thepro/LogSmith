package com.logsmith.core.dto.response;

import com.logsmith.parser.dto.ParsedLogPreview;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PreviewParserProfileResponse {

    private List<ParsedLogPreview> results;
    private List<String> errors;
    private int successCount;
    private int failureCount;

    public static PreviewParserProfileResponse fromResults(List<ParsedLogPreview> results) {
        List<String> errors = new ArrayList<>();
        int failures = 0;

        for (ParsedLogPreview result : results) {
            if (result.getError() != null) {
                errors.add("Line " + result.getLineNumber() + ": " + result.getError());
                failures++;
            }
        }

        return PreviewParserProfileResponse.builder()
                .results(results)
                .errors(errors)
                .successCount(results.size() - failures)
                .failureCount(failures)
                .build();
    }
}

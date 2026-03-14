package com.logsmith.core.parser;

import com.logsmith.core.dto.response.ParsedLogPreview;

import java.util.List;
import java.util.Map;

public interface ParsingEngine {

    Map<String, Object> parse(String rawLine, String parsingRulesJson);

    default List<ParsedLogPreview> parseAll(List<String> lines, String parsingRulesJson) {
        return java.util.stream.IntStream.range(0, lines.size())
                .mapToObj(i -> {
                    try {
                        Map<String, Object> parsed = parse(lines.get(i), parsingRulesJson);
                        return ParsedLogPreview.success(i + 1, lines.get(i), parsed);
                    } catch (Exception e) {
                        return ParsedLogPreview.failure(i + 1, lines.get(i), e.getMessage());
                    }
                })
                .toList();
    }
}

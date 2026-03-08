package com.logsmith.core.parser;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.logsmith.core.dto.parser.FieldMapping;
import com.logsmith.core.dto.parser.GrokParsingRules;
import io.krakens.grok.api.Grok;
import io.krakens.grok.api.GrokCompiler;
import io.krakens.grok.api.Match;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class GrokParsingEngine implements ParsingEngine {

    private final ObjectMapper objectMapper;
    private final GrokCompiler grokCompiler;

    public GrokParsingEngine(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.grokCompiler = GrokCompiler.newInstance();
        this.grokCompiler.registerDefaultPatterns();
    }

    @Override
    public Map<String, Object> parse(String rawLine, String parsingRulesJson) {
        if (parsingRulesJson == null || parsingRulesJson.isBlank()) {
            throw new ParsingException("Grok parsing rules are required");
        }

        try {
            GrokParsingRules rules = objectMapper.readValue(parsingRulesJson, GrokParsingRules.class);

            if (rules.getPattern() == null || rules.getPattern().isBlank()) {
                throw new ParsingException("Grok pattern is required");
            }

            GrokCompiler compiler;
            if (rules.getCustomPatterns() != null && !rules.getCustomPatterns().isEmpty()) {
                compiler = GrokCompiler.newInstance();
                compiler.registerDefaultPatterns();
                for (Map.Entry<String, String> entry : rules.getCustomPatterns().entrySet()) {
                    compiler.register(entry.getKey(), entry.getValue());
                }
            } else {
                compiler = this.grokCompiler;
            }

            Grok grok = compiler.compile(rules.getPattern());
            Match match = grok.match(rawLine);
            Map<String, Object> captured = match.capture();

            if (captured.isEmpty()) {
                throw new ParsingException("Pattern did not match input line");
            }

            Map<String, Object> cleaned = removeNullValues(captured);
            return applyFieldMappings(cleaned, rules.getFieldMappings());
        } catch (JsonProcessingException e) {
            throw new ParsingException("Invalid grok parsing rules JSON: " + e.getOriginalMessage());
        }
    }

    private Map<String, Object> removeNullValues(Map<String, Object> source) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            if (entry.getValue() != null) {
                result.put(entry.getKey(), entry.getValue());
            }
        }
        return result;
    }

    private Map<String, Object> applyFieldMappings(Map<String, Object> parsed, List<FieldMapping> mappings) {
        if (mappings == null || mappings.isEmpty()) {
            return parsed;
        }

        Map<String, FieldMapping> mappingsByField = new LinkedHashMap<>();
        for (FieldMapping mapping : mappings) {
            mappingsByField.put(mapping.getSourceField(), mapping);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : parsed.entrySet()) {
            FieldMapping mapping = mappingsByField.get(entry.getKey());

            if (mapping != null) {
                if (mapping.getAction() == FieldMapping.FieldAction.DROP) {
                    continue;
                }
                String outputKey = mapping.getRename() != null ? mapping.getRename() : entry.getKey();
                result.put(outputKey, entry.getValue());
            } else {
                result.put(entry.getKey(), entry.getValue());
            }
        }

        return result;
    }
}

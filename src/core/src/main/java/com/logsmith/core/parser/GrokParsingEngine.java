package com.logsmith.core.parser;

import com.logsmith.core.dto.parser.FieldMapping;
import com.logsmith.core.dto.parser.GrokParsingRules;
import io.krakens.grok.api.Grok;
import io.krakens.grok.api.GrokCompiler;
import io.krakens.grok.api.Match;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class GrokParsingEngine implements ParsingEngine {

    private final JsonMapper jsonMapper;

    public GrokParsingEngine(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    @Override
    public Map<String, Object> parse(String rawLine, String parsingRulesJson) {
        if (parsingRulesJson == null || parsingRulesJson.isBlank()) {
            throw new ParsingException("Grok parsing rules are required");
        }

        try {
            GrokParsingRules rules = jsonMapper.readValue(parsingRulesJson, GrokParsingRules.class);

            if (rules.getPattern() == null || rules.getPattern().isBlank()) {
                throw new ParsingException("Grok pattern is required");
            }

            GrokCompiler compiler = GrokCompiler.newInstance();
            compiler.registerDefaultPatterns();
            if (rules.getCustomPatterns() != null && !rules.getCustomPatterns().isEmpty()) {
                for (Map.Entry<String, String> entry : rules.getCustomPatterns().entrySet()) {
                    compiler.register(entry.getKey(), entry.getValue());
                }
            }

            Grok grok = compiler.compile(rules.getPattern());
            Match match = grok.match(rawLine);
            Map<String, Object> captured = match.capture();

            if (captured.isEmpty()) {
                throw new ParsingException("Pattern did not match input line");
            }

            Map<String, Object> cleaned = removeNullValues(captured);
            return applyFieldMappings(cleaned, rules.getFieldMappings());
        } catch (JacksonException e) {
            throw new ParsingException("Invalid grok parsing rules JSON: " + e.getOriginalMessage());
        } catch (ParsingException e) {
            throw e;
        } catch (Exception e) {
            String message = e.getMessage();
            if (message != null && message.contains("No definition for key")) {
                String patternName = message.replaceAll(".*No definition for key '([^']*)'.*", "$1");
                throw new ParsingException(
                        "Unknown grok pattern: '" + patternName + "'. Pattern names are case-sensitive. " +
                        "Use %{WORD}, %{IP}, %{NUMBER}, etc. Check the pattern reference for available patterns.");
            }
            throw new ParsingException("Grok pattern error: " + message);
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

package com.logsmith.parser;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.logsmith.parser.dto.FieldMapping;
import com.logsmith.parser.dto.GrokParsingRules;
import com.logsmith.parser.dto.ParsedLogPreview;
import io.krakens.grok.api.Grok;
import io.krakens.grok.api.GrokCompiler;
import io.krakens.grok.api.Match;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public class GrokParsingEngine implements ParsingEngine {

    private final JsonMapper jsonMapper;
    private final Cache<String, Grok> grokCache = Caffeine.newBuilder()
            .maximumSize(100)
            .build();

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
            validatePattern(rules);
            Grok grok = compileGrok(rules);
            Set<String> userNamedFields = GrokPatternPreprocessor.extractNamedFields(rules.getPattern());
            return matchAndProcess(rawLine, grok, rules.getFieldMappings(), userNamedFields);
        } catch (JacksonException e) {
            throw new ParsingException("Invalid grok parsing rules JSON: " + e.getOriginalMessage());
        } catch (ParsingException e) {
            throw e;
        } catch (Exception e) {
            throw wrapException(e);
        }
    }

    @Override
    public List<ParsedLogPreview> parseAll(List<String> lines, String parsingRulesJson) {
        if (parsingRulesJson == null || parsingRulesJson.isBlank()) {
            throw new ParsingException("Grok parsing rules are required");
        }

        try {
            GrokParsingRules rules = jsonMapper.readValue(parsingRulesJson, GrokParsingRules.class);
            validatePattern(rules);
            Grok grok = compileGrok(rules);
            Set<String> userNamedFields = GrokPatternPreprocessor.extractNamedFields(rules.getPattern());

            List<ParsedLogPreview> results = new ArrayList<>(lines.size());
            for (int i = 0; i < lines.size(); i++) {
                try {
                    Map<String, Object> parsed = matchAndProcess(lines.get(i), grok, rules.getFieldMappings(), userNamedFields);
                    results.add(ParsedLogPreview.success(i + 1, lines.get(i), parsed));
                } catch (Exception e) {
                    results.add(ParsedLogPreview.failure(i + 1, lines.get(i), e.getMessage()));
                }
            }
            return results;
        } catch (JacksonException e) {
            throw new ParsingException("Invalid grok parsing rules JSON: " + e.getOriginalMessage());
        } catch (ParsingException e) {
            throw e;
        } catch (Exception e) {
            throw wrapException(e);
        }
    }

    private void validatePattern(GrokParsingRules rules) {
        if (rules.getPattern() == null || rules.getPattern().isBlank()) {
            throw new ParsingException("Grok pattern is required");
        }
    }

    private Grok compileGrok(GrokParsingRules rules) {
        String cacheKey = computeCacheKey(rules);
        return grokCache.get(cacheKey, k -> doCompileGrok(rules));
    }

    private Grok doCompileGrok(GrokParsingRules rules) {
        GrokCompiler compiler = GrokCompiler.newInstance();
        compiler.registerDefaultPatterns();

        // Override DATA/GREEDYDATA to match across newlines so multi-line
        // log entries (e.g. stack traces merged by Vector/Fluent-Bit) are
        // captured in a single field like %{GREEDYDATA:message}.
        compiler.register("DATA", "[\\s\\S]*?");
        compiler.register("GREEDYDATA", "[\\s\\S]*");

        if (rules.getCustomPatterns() != null && !rules.getCustomPatterns().isEmpty()) {
            for (Map.Entry<String, String> entry : rules.getCustomPatterns().entrySet()) {
                compiler.register(entry.getKey(), entry.getValue());
            }
        }

        String preprocessed = GrokPatternPreprocessor.preprocess(rules.getPattern());
        return compiler.compile(preprocessed);
    }

    String computeCacheKey(GrokParsingRules rules) {
        StringBuilder sb = new StringBuilder();
        sb.append(rules.getPattern());
        if (rules.getCustomPatterns() != null && !rules.getCustomPatterns().isEmpty()) {
            sb.append("|");
            new TreeMap<>(rules.getCustomPatterns()).forEach((k, v) -> sb.append(k).append("=").append(v).append(","));
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            return sb.toString();
        }
    }

    private Map<String, Object> matchAndProcess(String rawLine, Grok grok,
                                                List<FieldMapping> fieldMappings, Set<String> userNamedFields) {
        Match match = grok.match(rawLine);
        Map<String, Object> captured = match.capture();

        if (captured.isEmpty()) {
            throw new ParsingException("Pattern did not match input line");
        }

        Map<String, Object> cleaned = removeNullValues(captured);
        Map<String, Object> filtered = filterToUserFields(cleaned, userNamedFields);
        return applyFieldMappings(filtered, fieldMappings);
    }

    private Map<String, Object> filterToUserFields(Map<String, Object> source, Set<String> userNamedFields) {
        if (userNamedFields.isEmpty()) {
            return source;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            if (userNamedFields.contains(entry.getKey())) {
                result.put(entry.getKey(), entry.getValue());
            }
        }
        return result;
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

    private ParsingException wrapException(Exception e) {
        String message = e.getMessage();
        if (message != null && message.contains("No definition for key")) {
            String patternName = message.replaceAll(".*No definition for key '([^']*)'.*", "$1");
            return new ParsingException(
                    "Unknown grok pattern: '" + patternName + "'. Pattern names are CASE-SENSITIVE. " +
                    "Use %{WORD}, %{IP}, %{NUMBER}, etc. Check the pattern reference for available patterns.");
        }
        return new ParsingException("Grok pattern error: " + message);
    }
}

package com.logsmith.core.parser;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.logsmith.core.dto.parser.FieldMapping;
import com.logsmith.core.dto.parser.RegexParsingRules;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class RegexParsingEngine implements ParsingEngine {

    private static final long PARSE_TIMEOUT_MS = 100;
    private final ObjectMapper objectMapper;
    private final ExecutorService executor;

    public RegexParsingEngine(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.executor = Executors.newVirtualThreadPerTaskExecutor();
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdown();
    }

    @Override
    public Map<String, Object> parse(String rawLine, String parsingRulesJson) {
        if (parsingRulesJson == null || parsingRulesJson.isBlank()) {
            throw new ParsingException("Regex parsing rules are required");
        }

        try {
            RegexParsingRules rules = objectMapper.readValue(parsingRulesJson, RegexParsingRules.class);

            if (rules.getPattern() == null || rules.getPattern().isBlank()) {
                throw new ParsingException("Regex pattern is required");
            }

            int flags = buildFlags(rules.getFlags());
            Pattern pattern = Pattern.compile(rules.getPattern(), flags);

            Map<String, Object> captured = matchWithTimeout(pattern, rawLine);
            return applyFieldMappings(captured, rules.getFieldMappings());
        } catch (JsonProcessingException e) {
            throw new ParsingException("Invalid regex parsing rules JSON: " + e.getOriginalMessage());
        }
    }

    private Map<String, Object> matchWithTimeout(Pattern pattern, String input) {
        Callable<Map<String, Object>> task = () -> {
            Matcher matcher = pattern.matcher(input);
            if (!matcher.find()) {
                throw new ParsingException("Pattern did not match input line");
            }
            return extractNamedGroups(matcher);
        };

        Future<Map<String, Object>> future = executor.submit(task);
        try {
            return future.get(PARSE_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new ParsingException("Regex matching timed out (possible catastrophic backtracking)");
        } catch (ExecutionException e) {
            if (e.getCause() instanceof ParsingException pe) {
                throw pe;
            }
            throw new ParsingException("Regex matching failed: " + e.getCause().getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ParsingException("Regex matching interrupted");
        }
    }

    private Map<String, Object> extractNamedGroups(Matcher matcher) {
        Map<String, Object> result = new LinkedHashMap<>();
        String pattern = matcher.pattern().pattern();

        List<String> groupNames = extractGroupNames(pattern);
        for (String name : groupNames) {
            String value = matcher.group(name);
            if (value != null) {
                result.put(name, value);
            }
        }

        return result;
    }

    List<String> extractGroupNames(String regex) {
        List<String> names = new java.util.ArrayList<>();
        Pattern namedGroupPattern = Pattern.compile("\\(\\?<([a-zA-Z][a-zA-Z0-9]*)>");
        Matcher m = namedGroupPattern.matcher(regex);
        while (m.find()) {
            names.add(m.group(1));
        }
        return names;
    }

    int buildFlags(List<String> flagNames) {
        if (flagNames == null || flagNames.isEmpty()) {
            return 0;
        }

        int flags = 0;
        for (String flag : flagNames) {
            flags |= switch (flag.toUpperCase()) {
                case "CASE_INSENSITIVE" -> Pattern.CASE_INSENSITIVE;
                case "MULTILINE" -> Pattern.MULTILINE;
                case "DOTALL" -> Pattern.DOTALL;
                case "UNICODE_CHARACTER_CLASS" -> Pattern.UNICODE_CHARACTER_CLASS;
                default -> 0;
            };
        }
        return flags;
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

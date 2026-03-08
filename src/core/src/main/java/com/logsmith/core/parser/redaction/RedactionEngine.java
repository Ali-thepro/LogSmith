package com.logsmith.core.parser.redaction;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logsmith.core.dto.parser.RedactionRulesDto;
import com.logsmith.core.dto.parser.RedactionRulesDto.RedactionRule;
import com.logsmith.core.dto.parser.RedactionRulesDto.RedactionScope;
import com.logsmith.core.dto.parser.RedactionRulesDto.RedactionType;
import com.logsmith.core.parser.ParsingException;
import lombok.extern.slf4j.Slf4j;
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
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

@Slf4j
@Component
public class RedactionEngine {

    private static final long REDACTION_TIMEOUT_MS = 200;
    private final ObjectMapper objectMapper;
    private final ExecutorService executor;

    public RedactionEngine(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.executor = Executors.newVirtualThreadPerTaskExecutor();
    }

    public Map<String, Object> applyRedaction(Map<String, Object> parsed, String redactionRulesJson) {
        if (redactionRulesJson == null || redactionRulesJson.isBlank()) {
            return parsed;
        }

        try {
            RedactionRulesDto rulesDto = objectMapper.readValue(redactionRulesJson, RedactionRulesDto.class);
            return applyRedaction(parsed, rulesDto);
        } catch (Exception e) {
            log.error("Failed to parse redaction rules, aborting to prevent data leak", e);
            throw new ParsingException("Invalid redaction rules configuration: " + e.getMessage());
        }
    }

    public Map<String, Object> applyRedaction(Map<String, Object> parsed, RedactionRulesDto rulesDto) {
        if (rulesDto == null || rulesDto.getRules() == null || rulesDto.getRules().isEmpty()) {
            return parsed;
        }

        List<RedactionRule> enabledRules = rulesDto.getRules().stream()
                .filter(RedactionRule::isEnabled)
                .toList();

        if (enabledRules.isEmpty()) {
            return parsed;
        }

        Map<String, Object> result = new LinkedHashMap<>(parsed);

        for (RedactionRule rule : enabledRules) {
            Pattern pattern = resolvePattern(rule);
            if (pattern == null) {
                continue;
            }

            String replacement = resolveReplacement(rule);

            if (rule.getScope() == RedactionScope.GLOBAL) {
                result = redactAllFields(result, pattern, replacement);
            } else if (rule.getScope() == RedactionScope.FIELD && rule.getScopeFields() != null) {
                result = redactSpecificFields(result, rule.getScopeFields(), pattern, replacement);
            }
        }

        return result;
    }

    Pattern resolvePattern(RedactionRule rule) {
        if (rule.getType() == RedactionType.BUILT_IN && rule.getBuiltInType() != null) {
            try {
                BuiltInRedactionPatterns builtIn = BuiltInRedactionPatterns.valueOf(rule.getBuiltInType());
                return builtIn.getPattern();
            } catch (IllegalArgumentException e) {
                return null;
            }
        }

        if (rule.getType() == RedactionType.CUSTOM && rule.getPattern() != null) {
            try {
                return Pattern.compile(rule.getPattern());
            } catch (PatternSyntaxException e) {
                log.warn("Invalid custom redaction pattern: {}", rule.getPattern(), e);
                return null;
            }
        }

        return null;
    }

    private String resolveReplacement(RedactionRule rule) {
        if (rule.getReplacement() != null) {
            return rule.getReplacement();
        }

        if (rule.getType() == RedactionType.BUILT_IN && rule.getBuiltInType() != null) {
            try {
                return BuiltInRedactionPatterns.valueOf(rule.getBuiltInType()).getDefaultReplacement();
            } catch (IllegalArgumentException e) {
                return "[REDACTED]";
            }
        }

        return "[REDACTED]";
    }

    private Map<String, Object> redactAllFields(Map<String, Object> source, Pattern pattern, String replacement) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            result.put(entry.getKey(), redactValue(entry.getValue(), pattern, replacement));
        }
        return result;
    }

    private Map<String, Object> redactSpecificFields(Map<String, Object> source, List<String> fields,
                                                      Pattern pattern, String replacement) {
        Map<String, Object> result = new LinkedHashMap<>(source);
        for (String field : fields) {
            if (result.containsKey(field)) {
                result.put(field, redactValue(result.get(field), pattern, replacement));
            }
        }
        return result;
    }

    private Object redactValue(Object value, Pattern pattern, String replacement) {
        if (value instanceof String str) {
            return redactWithTimeout(str, pattern, replacement);
        }
        return value;
    }

    private String redactWithTimeout(String input, Pattern pattern, String replacement) {
        Callable<String> task = () -> pattern.matcher(input).replaceAll(replacement);
        Future<String> future = executor.submit(task);
        try {
            return future.get(REDACTION_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            log.warn("Redaction timed out for pattern: {}", pattern.pattern());
            return input;
        } catch (ExecutionException e) {
            log.warn("Redaction failed for pattern: {}", pattern.pattern(), e);
            return input;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return input;
        }
    }
}

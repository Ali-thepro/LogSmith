package com.logsmith.parser.redaction;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.logsmith.parser.ParsingException;
import com.logsmith.parser.dto.RedactionRulesDto;
import com.logsmith.parser.dto.RedactionRulesDto.RedactionRule;
import com.logsmith.parser.dto.RedactionRulesDto.RedactionScope;
import com.logsmith.parser.dto.RedactionRulesDto.RedactionType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class RedactionEngine {

    private static final Logger log = LoggerFactory.getLogger(RedactionEngine.class);
    private static final long REDACTION_TIMEOUT_MS = 200;
    private final JsonMapper jsonMapper;
    private final ExecutorService executor;
    private final Cache<String, Pattern> customPatternCache = Caffeine.newBuilder()
            .maximumSize(200)
            .build();

    public RedactionEngine(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
        this.executor = Executors.newVirtualThreadPerTaskExecutor();
    }

    public Map<String, Object> applyRedaction(Map<String, Object> parsed, String redactionRulesJson) {
        if (redactionRulesJson == null || redactionRulesJson.isBlank()) {
            return parsed;
        }

        try {
            RedactionRulesDto rulesDto = jsonMapper.readValue(redactionRulesJson, RedactionRulesDto.class);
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

    public String redactString(String input, RedactionRulesDto rulesDto) {
        if (input == null || rulesDto == null || rulesDto.getRules() == null) {
            return input;
        }

        String result = input;
        for (RedactionRule rule : rulesDto.getRules()) {
            if (!rule.isEnabled()) {
                continue;
            }
            Pattern pattern = resolvePattern(rule);
            if (pattern == null) {
                continue;
            }
            String replacement = resolveReplacement(rule);
            result = redactWithTimeout(result, pattern, replacement);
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
            return customPatternCache.get(rule.getPattern(), patternStr -> {
                try {
                    return Pattern.compile(patternStr);
                } catch (PatternSyntaxException e) {
                    log.warn("Invalid custom redaction pattern: {}", patternStr, e);
                    return null;
                }
            });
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

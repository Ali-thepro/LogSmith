package com.logsmith.core.parser.detection;

import com.logsmith.parser.model.LogFormat;
import com.logsmith.core.parser.template.ParserTemplate;
import com.logsmith.core.parser.template.TemplateRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.regex.Pattern;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class DetectionService {

    private static final double JSON_THRESHOLD = 0.8;
    private static final double TEMPLATE_THRESHOLD = 0.7;
    private static final int MAX_LINE_LENGTH = 10_000;

    private final JsonMapper jsonMapper;
    private final TemplateRegistry templateRegistry;

    public DetectionService(JsonMapper jsonMapper, TemplateRegistry templateRegistry) {
        this.jsonMapper = jsonMapper;
        this.templateRegistry = templateRegistry;
    }

    public DetectionResult detect(List<String> sampleLines) {
        if (sampleLines == null || sampleLines.isEmpty()) {
            return fallbackResult();
        }

        List<String> nonEmpty = sampleLines.stream()
                .filter(line -> line != null && !line.isBlank())
                .map(line -> line.length() > MAX_LINE_LENGTH ? line.substring(0, MAX_LINE_LENGTH) : line)
                .toList();

        if (nonEmpty.isEmpty()) {
            return fallbackResult();
        }

        DetectionResult jsonResult = detectJson(nonEmpty);
        if (jsonResult != null) {
            return jsonResult;
        }

        DetectionResult templateResult = detectTemplate(nonEmpty);
        if (templateResult != null) {
            return templateResult;
        }

        return fallbackResult();
    }

    private DetectionResult detectJson(List<String> lines) {
        int jsonCount = 0;
        Map<String, Object> firstParsed = null;

        for (String line : lines) {
            try {
                Map<String, Object> parsed = jsonMapper.readValue(line.trim(), new TypeReference<>() {});
                jsonCount++;
                if (firstParsed == null) {
                    firstParsed = parsed;
                }
            } catch (JacksonException ignored) {
                // Not JSON
            }
        }

        double ratio = (double) jsonCount / lines.size();
        if (ratio >= JSON_THRESHOLD && firstParsed != null) {
            Map<String, Object> fieldTree = buildFieldTree(firstParsed);

            String timestampField = guessTimestampField(firstParsed);
            String suggestedTemplate = hasCommonJsonFields(firstParsed) ? "json-structured" : null;
            String templateName = suggestedTemplate != null
                    ? templateRegistry.getTemplate(suggestedTemplate).map(ParserTemplate::getName).orElse(null)
                    : null;

            return DetectionResult.builder()
                    .detectedFormat(LogFormat.JSON)
                    .confidence(ratio)
                    .suggestedTemplateId(suggestedTemplate)
                    .suggestedTemplateName(templateName)
                    .fieldTree(fieldTree)
                    .suggestedTimestampField(timestampField)
                    .suggestedTimestampFormat(guessTimestampFormat(firstParsed, timestampField))
                    .build();
        }

        return null;
    }

    private DetectionResult detectTemplate(List<String> lines) {
        for (ParserTemplate template : templateRegistry.getAllTemplates()) {
            List<Pattern> compiledPatterns = templateRegistry.getCompiledDetectionPatterns(template.getId());
            if (compiledPatterns.isEmpty()) {
                continue;
            }

            int matchCount = 0;
            for (String line : lines) {
                for (Pattern pattern : compiledPatterns) {
                    if (pattern.matcher(line).find()) {
                        matchCount++;
                        break;
                    }
                }
            }

            double ratio = (double) matchCount / lines.size();
            if (ratio >= TEMPLATE_THRESHOLD) {
                return DetectionResult.builder()
                        .detectedFormat(template.getParserType())
                        .confidence(ratio)
                        .suggestedTemplateId(template.getId())
                        .suggestedTemplateName(template.getName())
                        .suggestedPattern(template.getPattern())
                        .suggestedTimestampField(template.getSuggestedTimestampField())
                        .suggestedTimestampFormat(template.getSuggestedTimestampFormat())
                        .build();
            }
        }

        return null;
    }

    private DetectionResult fallbackResult() {
        return DetectionResult.builder()
                .detectedFormat(LogFormat.GROK)
                .confidence(0.0)
                .build();
    }

    private Map<String, Object> buildFieldTree(Map<String, Object> parsed) {
        Map<String, Object> tree = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : parsed.entrySet()) {
            Map<String, Object> fieldInfo = new LinkedHashMap<>();
            fieldInfo.put("type", guessFieldType(entry.getValue()));
            fieldInfo.put("sample", String.valueOf(entry.getValue()));
            tree.put(entry.getKey(), fieldInfo);
        }
        return tree;
    }

    private String guessFieldType(Object value) {
        if (value instanceof Number) {
            if (value instanceof Integer || value instanceof Long) {
                return "integer";
            }
            return "number";
        }
        if (value instanceof Boolean) {
            return "boolean";
        }
        if (value instanceof Map) {
            return "object";
        }
        if (value instanceof List) {
            return "array";
        }
        if (value instanceof String str) {
            if (str.matches("\\d{4}-\\d{2}-\\d{2}[T ].*")) {
                return "date";
            }
            if (str.matches("\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}")) {
                return "ip";
            }
        }
        return "keyword";
    }

    private String guessTimestampField(Map<String, Object> parsed) {
        List<String> commonNames = List.of("timestamp", "@timestamp", "time", "datetime", "date", "ts");
        for (String name : commonNames) {
            if (parsed.containsKey(name)) {
                return name;
            }
        }
        return null;
    }

    private String guessTimestampFormat(Map<String, Object> parsed, String timestampField) {
        if (timestampField == null || !parsed.containsKey(timestampField)) {
            return null;
        }

        String value = String.valueOf(parsed.get(timestampField));

        if (value.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{9}Z?")) {
            return "yyyy-MM-dd'T'HH:mm:ss.SSSSSSSSSZ";
        }
        if (value.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{1,3}Z?")) {
            return "yyyy-MM-dd'T'HH:mm:ss.SSSZ";
        }
        if (value.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d+Z?")) {
            return "yyyy-MM-dd'T'HH:mm:ss.SSSSSSZ";
        }
        if (value.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z?")) {
            return "yyyy-MM-dd'T'HH:mm:ss";
        }
        if (value.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}.*")) {
            return "yyyy-MM-dd HH:mm:ss";
        }

        return null;
    }

    private boolean hasCommonJsonFields(Map<String, Object> parsed) {
        return parsed.containsKey("level") || parsed.containsKey("message") || parsed.containsKey("logger");
    }
}

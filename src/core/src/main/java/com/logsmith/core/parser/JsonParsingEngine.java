package com.logsmith.core.parser;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.logsmith.core.dto.parser.FieldMapping;
import com.logsmith.core.dto.parser.JsonParsingRules;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class JsonParsingEngine implements ParsingEngine {

    private final ObjectMapper objectMapper;

    public JsonParsingEngine(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Map<String, Object> parse(String rawLine, String parsingRulesJson) {
        try {
            Map<String, Object> jsonMap = objectMapper.readValue(rawLine, new TypeReference<>() {});

            if (parsingRulesJson == null || parsingRulesJson.isBlank()) {
                return jsonMap;
            }

            JsonParsingRules rules = objectMapper.readValue(parsingRulesJson, JsonParsingRules.class);
            Map<String, Object> flattened = flatten(jsonMap, rules.getFlattenDepth());
            return applyFieldMappings(flattened, rules);
        } catch (JsonProcessingException e) {
            throw new ParsingException("Invalid JSON: " + e.getOriginalMessage());
        }
    }

    private static final int MAX_FLATTEN_DEPTH = 10;

    Map<String, Object> flatten(Map<String, Object> source, int maxDepth) {
        int boundedDepth = Math.min(Math.max(maxDepth, 0), MAX_FLATTEN_DEPTH);
        if (boundedDepth <= 0) {
            return new LinkedHashMap<>(source);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        flattenRecursive(source, "", boundedDepth, 0, result);
        return result;
    }

    @SuppressWarnings("unchecked")
    private void flattenRecursive(Map<String, Object> source, String prefix, int maxDepth, int currentDepth,
                                  Map<String, Object> result) {
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            String key = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
            Object value = entry.getValue();

            if (value instanceof Map<?, ?> nested && currentDepth < maxDepth) {
                flattenRecursive((Map<String, Object>) nested, key, maxDepth, currentDepth + 1, result);
            } else {
                result.put(key, value);
            }
        }
    }

    private Map<String, Object> applyFieldMappings(Map<String, Object> parsed, JsonParsingRules rules) {
        List<JsonParsingRules.JsonFieldMapping> fields = rules.getFields();
        if (fields == null || fields.isEmpty()) {
            return parsed;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, JsonParsingRules.JsonFieldMapping> mappingsByPath = new LinkedHashMap<>();

        for (JsonParsingRules.JsonFieldMapping field : fields) {
            mappingsByPath.put(field.getSourcePath(), field);
        }

        for (Map.Entry<String, Object> entry : parsed.entrySet()) {
            JsonParsingRules.JsonFieldMapping mapping = mappingsByPath.get(entry.getKey());

            if (mapping != null) {
                if (mapping.getAction() == FieldMapping.FieldAction.DROP) {
                    continue;
                }
                String outputKey = mapping.getRename() != null ? mapping.getRename() : entry.getKey();
                result.put(outputKey, entry.getValue());
            } else if (!rules.isDropUnmapped()) {
                result.put(entry.getKey(), entry.getValue());
            }
        }

        return result;
    }
}

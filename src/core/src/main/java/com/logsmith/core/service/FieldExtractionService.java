package com.logsmith.core.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.logsmith.core.entity.LogFormat;
import com.logsmith.core.parser.GrokPatternPreprocessor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class FieldExtractionService {

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Extracts field names from parsing rules based on format type.
     * Returns a JSON array string of field names, e.g. ["level","message","status_code"]
     */
    public String extractFields(LogFormat format, String parsingRules) {
        if (parsingRules == null || parsingRules.isBlank()) {
            return "[]";
        }

        try {
            List<String> fields = switch (format) {
                case GROK -> extractGrokFields(parsingRules);
                case JSON -> extractJsonFields(parsingRules);
            };
            return objectMapper.writeValueAsString(fields);
        } catch (Exception e) {
            log.warn("Failed to extract fields from parsing rules: {}", e.getMessage());
            return "[]";
        }
    }

    private List<String> extractGrokFields(String parsingRules) throws Exception {
        JsonNode rulesNode = objectMapper.readTree(parsingRules);
        String pattern = rulesNode.path("pattern").asText("");

        Set<String> fields = GrokPatternPreprocessor.extractNamedFields(pattern);

        JsonNode mappings = rulesNode.path("fieldMappings");
        if (mappings.isArray()) {
            for (JsonNode mapping : mappings) {
                String sourceField = mapping.path("sourceField").asText(null);
                if (sourceField != null && !sourceField.isEmpty()) {
                    fields.add(sourceField);
                }
            }
        }

        return new ArrayList<>(fields);
    }

    private List<String> extractJsonFields(String parsingRules) throws Exception {
        JsonNode rulesNode = objectMapper.readTree(parsingRules);
        JsonNode fieldsNode = rulesNode.path("fields");

        List<String> result = new ArrayList<>();
        if (fieldsNode.isArray()) {
            for (JsonNode field : fieldsNode) {
                String action = field.path("action").asText("KEEP");
                if ("KEEP".equals(action)) {
                    String rename = field.path("rename").asText(null);
                    String sourcePath = field.path("sourcePath").asText(null);
                    String fieldName = (rename != null && !rename.isEmpty()) ? rename : sourcePath;
                    if (fieldName != null) {
                        result.add(fieldName);
                    }
                }
            }
        }

        return result;
    }
}

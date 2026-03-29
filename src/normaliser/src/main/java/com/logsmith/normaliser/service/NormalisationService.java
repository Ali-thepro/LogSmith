package com.logsmith.normaliser.service;

import com.logsmith.parser.dto.ParserProfileDto;
import com.logsmith.parser.ParsingEngine;
import com.logsmith.parser.ParsingEngineFactory;
import com.logsmith.parser.dto.RedactionRulesDto;
import com.logsmith.parser.model.LogWrapper;
import com.logsmith.parser.model.TimestampSource;
import com.logsmith.parser.redaction.RedactionEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class NormalisationService {

    private static final Set<String> SYSTEM_FIELDS = Set.of(
            "@timestamp", "tenant_id", "service_id", "ingested_at",
            "raw", "parser_profile_version"
    );

    private final ParsingEngineFactory parsingEngineFactory;
    private final RedactionEngine redactionEngine;
    private final JsonMapper jsonMapper;

    public Map<String, Object> normalise(LogWrapper wrapper, ParserProfileDto profile) {
        String rawLine = extractRawLine(wrapper);

        ParsingEngine engine = parsingEngineFactory.getEngine(profile.getFormat());
        Map<String, Object> parsed = engine.parse(rawLine, profile.getParsingRules());

        Map<String, Object> redacted = redactionEngine.applyRedaction(parsed, profile.getRedactionRules());

        String redactedRaw = redactRawLine(rawLine, profile.getRedactionRules());

        String timestamp = extractTimestamp(redacted, profile, wrapper);

        return buildDocument(wrapper, profile, redacted, redactedRaw, timestamp);
    }

    private String extractRawLine(LogWrapper wrapper) {
        Object payload = wrapper.getPayload();
        if (payload instanceof String str) {
            return str;
        }
        try {
            return jsonMapper.writeValueAsString(payload);
        } catch (Exception e) {
            return String.valueOf(payload);
        }
    }

    private String redactRawLine(String rawLine, String redactionRulesJson) {
        if (redactionRulesJson == null || redactionRulesJson.isBlank()) {
            return rawLine;
        }
        try {
            RedactionRulesDto rulesDto = jsonMapper.readValue(redactionRulesJson, RedactionRulesDto.class);
            return redactionEngine.redactString(rawLine, rulesDto);
        } catch (Exception e) {
            log.warn("Failed to redact raw line: {}", e.getMessage());
            return rawLine;
        }
    }

    private String extractTimestamp(Map<String, Object> parsed, ParserProfileDto profile,
                                    LogWrapper wrapper) {
        if (profile.getTimestampSource() == TimestampSource.FIELD
                && profile.getTimestampField() != null
                && parsed.containsKey(profile.getTimestampField())) {
            Object ts = parsed.get(profile.getTimestampField());
            if (ts != null) {
                return String.valueOf(ts);
            }
        }
        return wrapper.getIngestedAt();
    }

    private Map<String, Object> buildDocument(LogWrapper wrapper, ParserProfileDto profile,
                                               Map<String, Object> parsed, String redactedRaw,
                                               String timestamp) {
        Map<String, Object> doc = new LinkedHashMap<>();

        doc.put("@timestamp", timestamp);
        doc.put("tenant_id", wrapper.getTenantId().toString());
        doc.put("service_id", wrapper.getServiceId().toString());
        doc.put("ingested_at", wrapper.getIngestedAt());
        doc.put("raw", redactedRaw);
        doc.put("parser_profile_version", profile.getVersion());

        for (Map.Entry<String, Object> entry : parsed.entrySet()) {
            if (!SYSTEM_FIELDS.contains(entry.getKey())) {
                doc.put(entry.getKey(), entry.getValue());
            }
        }

        return doc;
    }
}

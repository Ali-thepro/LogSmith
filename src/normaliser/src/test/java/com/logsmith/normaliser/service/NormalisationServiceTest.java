package com.logsmith.normaliser.service;

import com.logsmith.parser.dto.ParserProfileDto;
import com.logsmith.parser.GrokParsingEngine;
import com.logsmith.parser.JsonParsingEngine;
import com.logsmith.parser.ParsingEngineFactory;
import com.logsmith.parser.model.LogFormat;
import com.logsmith.parser.model.LogWrapper;
import com.logsmith.parser.model.TimestampSource;
import com.logsmith.normaliser.metrics.NormaliserMetrics;
import com.logsmith.parser.redaction.RedactionEngine;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class NormalisationServiceTest {

    private NormalisationService service;

    @BeforeEach
    void setUp() {
        JsonMapper jsonMapper = JsonMapper.builder().build();
        GrokParsingEngine grokEngine = new GrokParsingEngine(jsonMapper);
        JsonParsingEngine jsonEngine = new JsonParsingEngine(jsonMapper);
        ParsingEngineFactory factory = new ParsingEngineFactory(jsonEngine, grokEngine);
        RedactionEngine redactionEngine = new RedactionEngine(jsonMapper);
        NormaliserMetrics metrics = new NormaliserMetrics(new SimpleMeterRegistry());
        service = new NormalisationService(factory, redactionEngine, jsonMapper, metrics);
    }

    @Test
    void shouldNormaliseWithGrokProfile() {
        UUID tenantId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();
        LogWrapper wrapper = new LogWrapper(tenantId, serviceId, UUID.randomUUID(),
                "ERROR something went wrong");

        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.GROK)
                .parsingRules("{\"pattern\": \"%{WORD:level} %{GREEDYDATA:message}\"}")
                .timestampSource(TimestampSource.INGEST_TIME)
                .version(1)
                .build();

        Map<String, Object> result = service.normalise(wrapper, profile);

        assertThat(result).containsKey("@timestamp");
        assertThat(result.get("tenant_id")).isEqualTo(tenantId.toString());
        assertThat(result.get("service_id")).isEqualTo(serviceId.toString());
        assertThat(result.get("level")).isEqualTo("ERROR");
        assertThat(result.get("message")).isEqualTo("something went wrong");
        assertThat(result.get("parser_profile_version")).isEqualTo(1);
        assertThat(result).containsKey("raw");
        assertThat(result).containsKey("ingested_at");
    }

    @Test
    void shouldNormaliseWithJsonProfile() {
        UUID tenantId = UUID.randomUUID();
        UUID serviceId = UUID.randomUUID();
        LogWrapper wrapper = new LogWrapper(tenantId, serviceId, UUID.randomUUID(),
                "{\"level\":\"INFO\",\"msg\":\"hello\"}");

        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.JSON)
                .timestampSource(TimestampSource.INGEST_TIME)
                .version(2)
                .build();

        Map<String, Object> result = service.normalise(wrapper, profile);

        assertThat(result.get("tenant_id")).isEqualTo(tenantId.toString());
        assertThat(result.get("level")).isEqualTo("INFO");
        assertThat(result.get("msg")).isEqualTo("hello");
        assertThat(result.get("parser_profile_version")).isEqualTo(2);
    }

    @Test
    void shouldFallbackToIngestTimeWhenTimestampSourceIsIngestTime() {
        LogWrapper wrapper = new LogWrapper(UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), "ERROR test");

        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.GROK)
                .parsingRules("{\"pattern\": \"%{WORD:level} %{GREEDYDATA:message}\"}")
                .timestampSource(TimestampSource.INGEST_TIME)
                .version(1)
                .build();

        Map<String, Object> result = service.normalise(wrapper, profile);

        assertThat(result.get("@timestamp")).isEqualTo(wrapper.getIngestedAt());
    }

    @Test
    void shouldExtractTimestampFromFieldWhenConfigured() {
        LogWrapper wrapper = new LogWrapper(UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), "{\"ts\":\"2025-01-15T10:30:00Z\",\"level\":\"ERROR\"}");

        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.JSON)
                .timestampSource(TimestampSource.FIELD)
                .timestampField("ts")
                .version(1)
                .build();

        Map<String, Object> result = service.normalise(wrapper, profile);

        assertThat(result.get("@timestamp")).isEqualTo("2025-01-15T10:30:00Z");
    }

    @Test
    void shouldRedactRawField() {
        LogWrapper wrapper = new LogWrapper(UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(),
                "{\"email\":\"user@test.com\",\"msg\":\"hello\"}");

        String redactionRules = """
                {"rules":[{"type":"BUILT_IN","builtInType":"EMAIL","scope":"GLOBAL","enabled":true}]}
                """;

        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.JSON)
                .timestampSource(TimestampSource.INGEST_TIME)
                .redactionRules(redactionRules)
                .version(1)
                .build();

        Map<String, Object> result = service.normalise(wrapper, profile);

        assertThat(result.get("email").toString()).contains("[REDACTED_EMAIL]");
        assertThat(result.get("raw").toString()).contains("[REDACTED_EMAIL]");
    }

    @Test
    void shouldNotOverwriteSystemFields() {
        LogWrapper wrapper = new LogWrapper(UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(),
                "{\"@timestamp\":\"user-timestamp\",\"tenant_id\":\"user-tenant\",\"data\":\"value\"}");

        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.JSON)
                .timestampSource(TimestampSource.INGEST_TIME)
                .version(1)
                .build();

        Map<String, Object> result = service.normalise(wrapper, profile);

        // System fields should be set by the normaliser, not by parsed data
        assertThat(result.get("tenant_id")).isEqualTo(wrapper.getTenantId().toString());
        assertThat(result.get("@timestamp")).isEqualTo(wrapper.getIngestedAt());
        // Non-system field passes through
        assertThat(result.get("data")).isEqualTo("value");
    }
}

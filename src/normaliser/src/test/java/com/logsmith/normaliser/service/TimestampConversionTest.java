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

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that {@link NormalisationService#normalise} converts non-ISO timestamps
 * produced by common log shippers into strict ISO 8601 values that OpenSearch's
 * {@code date} type accepts.
 */
class TimestampConversionTest {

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

    private static LogWrapper wrapper(String payload) {
        return new LogWrapper(UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), payload);
    }

    @Test
    void passesThroughIso8601Timestamp() {
        LogWrapper w = wrapper("{\"ts\":\"2026-04-14T11:18:38Z\"}");
        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.JSON)
                .timestampSource(TimestampSource.FIELD)
                .timestampField("ts")
                .version(1)
                .build();

        Map<String, Object> result = service.normalise(w, profile);

        assertThat(result.get("@timestamp")).isEqualTo("2026-04-14T11:18:38Z");
    }

    @Test
    void convertsApacheAccessLogFormat() {
        LogWrapper w = wrapper("{\"ts\":\"14/Apr/2026:11:18:38 +0000\"}");
        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.JSON)
                .timestampSource(TimestampSource.FIELD)
                .timestampField("ts")
                .timestampFormat("dd/MMM/yyyy:HH:mm:ss Z")
                .version(1)
                .build();

        Map<String, Object> result = service.normalise(w, profile);

        Instant parsed = Instant.parse((String) result.get("@timestamp"));
        assertThat(parsed).isEqualTo(Instant.parse("2026-04-14T11:18:38Z"));
    }

    @Test
    void convertsRfc3164SyslogUsingCurrentYear() {
        LogWrapper w = wrapper("{\"ts\":\"Apr 14 11:18:38\"}");
        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.JSON)
                .timestampSource(TimestampSource.FIELD)
                .timestampField("ts")
                .timestampFormat("MMM dd HH:mm:ss")
                .version(1)
                .build();

        Map<String, Object> result = service.normalise(w, profile);

        Instant parsed = Instant.parse((String) result.get("@timestamp"));
        int currentYear = LocalDate.now(ZoneOffset.UTC).getYear();
        assertThat(parsed).isEqualTo(
                Instant.parse(currentYear + "-04-14T11:18:38Z"));
    }

    @Test
    void convertsRfc5424Syslog() {
        LogWrapper w = wrapper("{\"ts\":\"2026-04-14T11:18:38.123+0000\"}");
        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.JSON)
                .timestampSource(TimestampSource.FIELD)
                .timestampField("ts")
                .timestampFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ")
                .version(1)
                .build();

        Map<String, Object> result = service.normalise(w, profile);

        Instant parsed = Instant.parse((String) result.get("@timestamp"));
        assertThat(parsed).isEqualTo(Instant.parse("2026-04-14T11:18:38.123Z"));
    }

    @Test
    void fallsBackToIngestedAtWhenFormatDoesNotMatch() {
        LogWrapper w = wrapper("{\"ts\":\"not-a-valid-timestamp\"}");
        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.JSON)
                .timestampSource(TimestampSource.FIELD)
                .timestampField("ts")
                .timestampFormat("dd/MMM/yyyy:HH:mm:ss Z")
                .version(1)
                .build();

        Map<String, Object> result = service.normalise(w, profile);

        assertThat(result.get("@timestamp")).isEqualTo(w.getIngestedAt());
    }

    @Test
    void fallsBackToIngestedAtWhenTimestampFieldMissing() {
        LogWrapper w = wrapper("{\"other\":\"value\"}");
        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.JSON)
                .timestampSource(TimestampSource.FIELD)
                .timestampField("ts")
                .timestampFormat("yyyy-MM-dd'T'HH:mm:ssZ")
                .version(1)
                .build();

        Map<String, Object> result = service.normalise(w, profile);

        assertThat(result.get("@timestamp")).isEqualTo(w.getIngestedAt());
    }

    @Test
    void fallsBackToIsoParsingWhenNoFormatProvided() {
        LogWrapper w = wrapper("{\"ts\":\"2026-04-14T11:18:38Z\"}");
        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.JSON)
                .timestampSource(TimestampSource.FIELD)
                .timestampField("ts")
                // no timestampFormat set
                .version(1)
                .build();

        Map<String, Object> result = service.normalise(w, profile);

        Instant parsed = Instant.parse((String) result.get("@timestamp"));
        assertThat(parsed).isEqualTo(Instant.parse("2026-04-14T11:18:38Z"));
    }

    @Test
    void fallsBackToIngestedAtWhenTimestampSourceIsIngestTime() {
        LogWrapper w = wrapper("{\"ts\":\"14/Apr/2026:11:18:38 +0000\"}");
        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.JSON)
                .timestampSource(TimestampSource.INGEST_TIME)
                .timestampField("ts")
                .timestampFormat("dd/MMM/yyyy:HH:mm:ss Z")
                .version(1)
                .build();

        Map<String, Object> result = service.normalise(w, profile);

        assertThat(result.get("@timestamp")).isEqualTo(w.getIngestedAt());
    }
}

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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class LogGenFormatTimestampTest {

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

    static Stream<Arguments> formatTimestamps() {
        return Stream.of(
                Arguments.of("springboot",      "2026-04-15T14:45:15.284Z"),
                Arguments.of("java-log4j2",     "2026-04-15 14:45:25,404"),
                Arguments.of("python-django",   "2026-04-15 14:45:25,404"),
                Arguments.of("python-flask",    "15/Apr/2026 14:45:25"),
                Arguments.of("python-fastapi",  "2026-04-15T14:45:15.284Z"),
                Arguments.of("python-stdlib",   "2026-04-15 14:45:25,404"),
                Arguments.of("go-slog",         "2026-04-15T14:45:25Z"),
                Arguments.of("go-gin",          "2026/04/15 - 14:45:25"),
                Arguments.of("go-logrus",       "2026-04-15T14:45:25Z"),
                Arguments.of("nodejs-express",  "15/Apr/2026:14:45:25 +0000"),
                Arguments.of("nodejs-winston",  "2026-04-15T14:45:25.875Z"),
                Arguments.of("ruby-rails",      "2026-04-15T14:45:25.123Z"),
                Arguments.of("ruby-sidekiq",    "2026-04-15T14:45:25.123Z"),
                Arguments.of("cpp-glog",        "0415 14:45:25.123456"),
                Arguments.of("c-stderr",        "2026-04-15 14:45:25"),
                Arguments.of("nginx-access",    "15/Apr/2026:14:45:25 +0000"),
                Arguments.of("apache-combined", "15/Apr/2026:14:45:25 +0000"),
                Arguments.of("syslog-rfc3164",  "Apr 15 14:45:25"),
                Arguments.of("syslog-rfc5424",  "2026-04-15T14:45:25.123Z"),
                Arguments.of("kubernetes-pod",  "2026-04-15T14:45:25.669794202Z"),
                Arguments.of("json-ecs",        "2026-04-15T14:45:25.404Z"),
                Arguments.of("flog-json",       "15/Apr/2026:14:45:25 +0000")
        );
    }

    @ParameterizedTest(name = "{0} — {1}")
    @MethodSource("formatTimestamps")
    void autoDetectsTimestampFromEveryLogGenFormat(String formatName, String rawTimestamp) {
        LogWrapper w = new LogWrapper(UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), "{\"ts\":\"" + rawTimestamp + "\"}");
        ParserProfileDto profile = ParserProfileDto.builder()
                .format(LogFormat.JSON)
                .timestampSource(TimestampSource.FIELD)
                .timestampField("ts")
                // No timestampFormat: exercise the Auto/fallback path.
                .version(1)
                .build();

        Map<String, Object> result = service.normalise(w, profile);
        String extracted = (String) result.get("@timestamp");

        assertThat(extracted)
                .as("format=%s input=%s — must yield a valid ISO instant, not fall back to ingestedAt", formatName, rawTimestamp)
                .isNotEqualTo(w.getIngestedAt());
        // Must be ISO-parseable.
        Instant.parse(extracted);
    }
}

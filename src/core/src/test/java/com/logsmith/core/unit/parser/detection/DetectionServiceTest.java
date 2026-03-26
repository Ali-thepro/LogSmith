package com.logsmith.core.unit.parser.detection;

import tools.jackson.databind.json.JsonMapper;
import com.logsmith.parser.model.LogFormat;
import com.logsmith.core.parser.detection.DetectionResult;
import com.logsmith.core.parser.detection.DetectionService;
import com.logsmith.core.parser.template.TemplateRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DetectionServiceTest {

    private DetectionService detectionService;

    @BeforeEach
    void setUp() {
        JsonMapper jsonMapper = new JsonMapper();
        TemplateRegistry templateRegistry = new TemplateRegistry(jsonMapper);
        templateRegistry.loadTemplates();
        detectionService = new DetectionService(jsonMapper, templateRegistry);
    }

    @Nested
    @DisplayName("JSON detection")
    class JsonDetection {

        @Test
        @DisplayName("should detect JSON when 80%+ lines parse as JSON")
        void shouldDetectJson() {
            List<String> lines = List.of(
                    "{\"level\":\"INFO\",\"message\":\"Request processed\",\"timestamp\":\"2024-01-15T10:30:00.000Z\"}",
                    "{\"level\":\"ERROR\",\"message\":\"Connection refused\",\"timestamp\":\"2024-01-15T10:30:01.000Z\"}",
                    "{\"level\":\"DEBUG\",\"message\":\"Cache hit\",\"timestamp\":\"2024-01-15T10:30:02.000Z\"}"
            );

            DetectionResult result = detectionService.detect(lines);

            assertThat(result.getDetectedFormat()).isEqualTo(LogFormat.JSON);
            assertThat(result.getConfidence()).isGreaterThanOrEqualTo(0.8);
            assertThat(result.getFieldTree()).isNotEmpty();
            assertThat(result.getSuggestedTimestampField()).isEqualTo("timestamp");
        }

        @Test
        @DisplayName("should suggest json-structured template for structured JSON")
        void shouldSuggestJsonStructuredTemplate() {
            List<String> lines = List.of(
                    "{\"level\":\"INFO\",\"message\":\"hello\",\"logger\":\"com.example.App\"}",
                    "{\"level\":\"ERROR\",\"message\":\"fail\",\"logger\":\"com.example.Auth\"}"
            );

            DetectionResult result = detectionService.detect(lines);

            assertThat(result.getDetectedFormat()).isEqualTo(LogFormat.JSON);
            assertThat(result.getSuggestedTemplateId()).isEqualTo("json-structured");
        }

        @Test
        @DisplayName("should detect field types in field tree")
        void shouldDetectFieldTypes() {
            List<String> lines = List.of(
                    "{\"timestamp\":\"2024-01-15T10:30:00.000Z\",\"count\":42,\"active\":true,\"ip\":\"192.168.1.1\"}"
            );

            DetectionResult result = detectionService.detect(lines);

            assertThat(result.getFieldTree()).containsKey("timestamp");
            assertThat(result.getFieldTree()).containsKey("count");
        }

        @Test
        @DisplayName("should not detect JSON when less than 80% parse")
        void shouldNotDetectJsonBelowThreshold() {
            List<String> lines = List.of(
                    "{\"level\":\"INFO\"}",
                    "not json at all",
                    "also not json",
                    "nope still not"
            );

            DetectionResult result = detectionService.detect(lines);

            assertThat(result.getDetectedFormat()).isNotEqualTo(LogFormat.JSON);
        }
    }

    @Nested
    @DisplayName("Template detection")
    class TemplateDetection {

        @Test
        @DisplayName("should detect nginx access log template")
        void shouldDetectNginxTemplate() {
            List<String> lines = List.of(
                    "172.16.0.1 - - [15/Jan/2024:10:30:00 +0000] \"GET /api/health HTTP/1.1\" 200 524 \"-\" \"curl/7.68.0\"",
                    "10.0.0.5 - admin [15/Jan/2024:10:30:01 +0000] \"POST /api/login HTTP/1.1\" 302 0 \"https://example.com\" \"Mozilla/5.0\"",
                    "192.168.1.100 - - [15/Jan/2024:10:30:02 +0000] \"GET /static/app.js HTTP/1.1\" 304 0 \"-\" \"Mozilla/5.0\""
            );

            DetectionResult result = detectionService.detect(lines);

            assertThat(result.getDetectedFormat()).isEqualTo(LogFormat.GROK);
            assertThat(result.getConfidence()).isGreaterThanOrEqualTo(0.7);
            assertThat(result.getSuggestedPattern()).isNotBlank();
            assertThat(result.getSuggestedTimestampField()).isNotBlank();
        }

        @Test
        @DisplayName("should detect syslog RFC 3164 template")
        void shouldDetectSyslogTemplate() {
            List<String> lines = List.of(
                    "Jan 15 10:30:00 web-server-01 sshd[12345]: Accepted publickey for root",
                    "Jan 15 10:30:01 db-server-02 kernel: Out of memory: Kill process",
                    "Jan 15 10:30:02 app-server-01 cron[5678]: (root) CMD (/usr/local/bin/backup.sh)"
            );

            DetectionResult result = detectionService.detect(lines);

            assertThat(result.getDetectedFormat()).isEqualTo(LogFormat.GROK);
            assertThat(result.getSuggestedTemplateId()).isEqualTo("syslog-rfc3164");
        }

        @Test
        @DisplayName("should detect syslog RFC 3164 with priority prefix")
        void shouldDetectSyslogWithPriority() {
            List<String> lines = List.of(
                    "<34>Oct 15 22:14:15 my-host-01 sudo: frank : TTY=pts/2 ; PWD=/home/frank ; USER=root ; COMMAND=/usr/bin/apt-get update",
                    "<13>Jan 15 10:30:00 web-server-01 sshd[12345]: Accepted publickey for root"
            );

            DetectionResult result = detectionService.detect(lines);

            assertThat(result.getDetectedFormat()).isEqualTo(LogFormat.GROK);
            assertThat(result.getSuggestedTemplateId()).isEqualTo("syslog-rfc3164");
        }

        @Test
        @DisplayName("should detect syslog RFC 5424 template")
        void shouldDetectSyslog5424Template() {
            List<String> lines = List.of(
                    "<165>1 2024-01-15T10:30:00.000Z web-server-01 myapp 1234 ID47 - Application started",
                    "<134>1 2024-01-15T10:30:01.000Z db-server-02 postgres 5678 BM270 - checkpoint starting"
            );

            DetectionResult result = detectionService.detect(lines);

            assertThat(result.getDetectedFormat()).isEqualTo(LogFormat.GROK);
            assertThat(result.getSuggestedTemplateId()).isEqualTo("syslog-rfc5424");
        }

        @Test
        @DisplayName("should detect syslog RFC 5424 with hyphenated app name")
        void shouldDetectSyslog5424WithHyphenatedAppName() {
            List<String> lines = List.of(
                    "<165>1 2023-10-15T22:14:15.003Z my-host-01.example.com app-name 1234 ID47 [exampleSDID@32473 iut=\"3\"] User logged in successfully."
            );

            DetectionResult result = detectionService.detect(lines);

            assertThat(result.getDetectedFormat()).isEqualTo(LogFormat.GROK);
            assertThat(result.getSuggestedTemplateId()).isEqualTo("syslog-rfc5424");
        }
    }

    @Nested
    @DisplayName("Fallback")
    class Fallback {

        @Test
        @DisplayName("should fallback to REGEX with 0 confidence for unknown formats")
        void shouldFallbackForUnknownFormat() {
            List<String> lines = List.of(
                    "some random text here",
                    "another random line of text",
                    "nothing structured about this"
            );

            DetectionResult result = detectionService.detect(lines);

            assertThat(result.getDetectedFormat()).isEqualTo(LogFormat.GROK);
            assertThat(result.getConfidence()).isEqualTo(0.0);
        }

        @Test
        @DisplayName("should fallback for null input")
        void shouldFallbackForNull() {
            DetectionResult result = detectionService.detect(null);

            assertThat(result.getDetectedFormat()).isEqualTo(LogFormat.GROK);
            assertThat(result.getConfidence()).isEqualTo(0.0);
        }

        @Test
        @DisplayName("should fallback for empty list")
        void shouldFallbackForEmptyList() {
            DetectionResult result = detectionService.detect(Collections.emptyList());

            assertThat(result.getDetectedFormat()).isEqualTo(LogFormat.GROK);
            assertThat(result.getConfidence()).isEqualTo(0.0);
        }

        @Test
        @DisplayName("should fallback for blank lines")
        void shouldFallbackForBlankLines() {
            DetectionResult result = detectionService.detect(List.of("", "  ", "\t"));

            assertThat(result.getDetectedFormat()).isEqualTo(LogFormat.GROK);
            assertThat(result.getConfidence()).isEqualTo(0.0);
        }
    }
}

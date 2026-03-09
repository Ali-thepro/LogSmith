package com.logsmith.core.unit.parser;

import com.logsmith.core.parser.GrokParsingEngine;
import com.logsmith.core.parser.ParsingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GrokParsingEngineTest {

    private GrokParsingEngine engine;

    @BeforeEach
    void setUp() {
        engine = new GrokParsingEngine(JsonMapper.builder().build());
    }

    @Nested
    @DisplayName("Basic grok parsing")
    class BasicParsing {

        @Test
        @DisplayName("should parse with COMBINEDAPACHELOG pattern")
        void shouldParseCombinedApacheLog() {
            String input = "127.0.0.1 - frank [10/Oct/2000:13:55:36 -0700] " +
                    "\"GET /apache_pb.gif HTTP/1.0\" 200 2326 " +
                    "\"http://www.example.com/start.html\" " +
                    "\"Mozilla/4.08 [en] (Win98; I ;Nav)\"";
            String rules = """
                    {"pattern":"%{COMBINEDAPACHELOG}"}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("clientip", "127.0.0.1")
                    .containsEntry("auth", "frank")
                    .containsEntry("verb", "GET")
                    .containsEntry("response", "200");
        }

        @Test
        @DisplayName("should parse with COMMONAPACHELOG pattern")
        void shouldParseCommonApacheLog() {
            String input = "127.0.0.1 - frank [10/Oct/2000:13:55:36 -0700] \"GET /apache_pb.gif HTTP/1.0\" 200 2326";
            String rules = """
                    {"pattern":"%{COMMONAPACHELOG}"}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("clientip", "127.0.0.1")
                    .containsEntry("auth", "frank")
                    .containsEntry("verb", "GET")
                    .containsEntry("response", "200");
        }

        @Test
        @DisplayName("should parse with simple named patterns")
        void shouldParseWithNamedPatterns() {
            String input = "192.168.1.1 INFO Request processed";
            String rules = """
                    {"pattern":"%{IP:client_ip} %{WORD:level} %{GREEDYDATA:message}"}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("client_ip", "192.168.1.1")
                    .containsEntry("level", "INFO")
                    .containsEntry("message", "Request processed");
        }

        @Test
        @DisplayName("should throw when pattern does not match")
        void shouldThrowOnNoMatch() {
            String rules = """
                    {"pattern":"%{IP:ip} %{WORD:method}"}""";

            assertThatThrownBy(() -> engine.parse("no match here", rules))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Pattern did not match");
        }

        @Test
        @DisplayName("should throw when rules are null")
        void shouldThrowOnNullRules() {
            assertThatThrownBy(() -> engine.parse("some line", null))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Grok parsing rules are required");
        }

        @Test
        @DisplayName("should throw when rules are blank")
        void shouldThrowOnBlankRules() {
            assertThatThrownBy(() -> engine.parse("some line", "   "))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Grok parsing rules are required");
        }

        @Test
        @DisplayName("should throw when pattern is blank")
        void shouldThrowOnBlankPattern() {
            assertThatThrownBy(() -> engine.parse("some line", """
                    {"pattern":""}"""))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Grok pattern is required");
        }
    }

    @Nested
    @DisplayName("Custom patterns")
    class CustomPatterns {

        @Test
        @DisplayName("should support custom grok patterns")
        void shouldSupportCustomPatterns() {
            String input = "STATUS=200 MSG=OK";
            String rules = """
                    {
                      "pattern":"%{CUSTOM_STATUS:status} MSG=%{WORD:msg}",
                      "customPatterns":{"CUSTOM_STATUS":"STATUS=[2-5]\\\\d{2}"}
                    }""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("status", "STATUS=200")
                    .containsEntry("msg", "OK");
        }

        @Test
        @DisplayName("should support multiple custom patterns")
        void shouldSupportMultipleCustomPatterns() {
            String input = "APP:myapp LEV:INFO";
            String rules = """
                    {
                      "pattern":"%{APP_NAME:app} %{LOG_LEVEL:level}",
                      "customPatterns":{
                        "APP_NAME":"APP:\\\\w+",
                        "LOG_LEVEL":"LEV:\\\\w+"
                      }
                    }""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("app", "APP:myapp")
                    .containsEntry("level", "LEV:INFO");
        }
    }

    @Nested
    @DisplayName("Unknown/invalid patterns (M4/M6)")
    class UnknownPatterns {

        @Test
        @DisplayName("should throw ParsingException with friendly message for unknown pattern like %{date}")
        void shouldThrowFriendlyMessageForUnknownPattern() {
            String rules = """
                    {"pattern":"%{date:timestamp} %{WORD:level}"}""";

            assertThatThrownBy(() -> engine.parse("2024-01-15 INFO", rules))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Unknown grok pattern")
                    .hasMessageContaining("date")
                    .hasMessageContaining("CASE-SENSITIVE");
        }

        @Test
        @DisplayName("should throw ParsingException for unknown pattern with descriptive guidance")
        void shouldProvidePatternGuidance() {
            String rules = """
                    {"pattern":"%{TIMESTAMP:ts} %{loglevel:lvl}"}""";

            assertThatThrownBy(() -> engine.parse("2024-01-15 INFO", rules))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("CASE-SENSITIVE")
                    .hasMessageContaining("pattern reference");
        }
    }

    @Nested
    @DisplayName("Thread safety (H7)")
    class ThreadSafety {

        @Test
        @DisplayName("should parse concurrently from multiple threads without errors")
        void shouldBeSafeUnderConcurrentAccess() throws InterruptedException {
            int threadCount = 10;
            CountDownLatch startLatch = new CountDownLatch(1);
            CountDownLatch doneLatch = new CountDownLatch(threadCount);
            CopyOnWriteArrayList<Map<String, Object>> results = new CopyOnWriteArrayList<>();
            CopyOnWriteArrayList<Throwable> errors = new CopyOnWriteArrayList<>();

            String rules = """
                    {"pattern":"%{IP:ip} %{WORD:method} %{GREEDYDATA:path}"}""";

            ExecutorService executor = Executors.newFixedThreadPool(threadCount);
            try {
                for (int i = 0; i < threadCount; i++) {
                    final int index = i;
                    executor.submit(() -> {
                        try {
                            startLatch.await();
                            String input = "10.0.0." + index + " GET /api/resource/" + index;
                            Map<String, Object> result = engine.parse(input, rules);
                            results.add(result);
                        } catch (Throwable t) {
                            errors.add(t);
                        } finally {
                            doneLatch.countDown();
                        }
                    });
                }

                startLatch.countDown();
                boolean completed = doneLatch.await(10, TimeUnit.SECONDS);

                assertThat(completed).isTrue();
                assertThat(errors).isEmpty();
                assertThat(results).hasSize(threadCount);

                for (Map<String, Object> result : results) {
                    assertThat(result)
                            .containsKey("ip")
                            .containsKey("method")
                            .containsKey("path");
                    assertThat(result.get("method")).isEqualTo("GET");
                }
            } finally {
                executor.shutdown();
                executor.awaitTermination(5, TimeUnit.SECONDS);
            }
        }
    }

    @Nested
    @DisplayName("Field mappings")
    class FieldMappings {

        @Test
        @DisplayName("should rename fields via KEEP mappings")
        void shouldRenameFields() {
            String input = "127.0.0.1 - frank [10/Oct/2000:13:55:36 -0700] \"GET /apache_pb.gif HTTP/1.0\" 200 2326";
            String rules = """
                    {
                      "pattern":"%{COMMONAPACHELOG}",
                      "fieldMappings":[
                        {"sourceField":"clientip","action":"KEEP","rename":"client_ip"},
                        {"sourceField":"auth","action":"DROP","rename":null}
                      ]
                    }""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("client_ip", "127.0.0.1")
                    .doesNotContainKey("clientip")
                    .doesNotContainKey("auth");
        }

        @Test
        @DisplayName("should DROP fields via mappings")
        void shouldDropFields() {
            String input = "192.168.1.1 INFO Request processed";
            String rules = """
                    {
                      "pattern":"%{IP:client_ip} %{WORD:level} %{GREEDYDATA:message}",
                      "fieldMappings":[
                        {"sourceField":"level","action":"DROP","rename":null}
                      ]
                    }""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("client_ip", "192.168.1.1")
                    .containsEntry("message", "Request processed")
                    .doesNotContainKey("level");
        }

        @Test
        @DisplayName("should keep unmapped fields when no mapping exists for them")
        void shouldKeepUnmappedFields() {
            String input = "192.168.1.1 INFO Request processed";
            String rules = """
                    {
                      "pattern":"%{IP:client_ip} %{WORD:level} %{GREEDYDATA:message}",
                      "fieldMappings":[
                        {"sourceField":"client_ip","action":"KEEP","rename":"ip"}
                      ]
                    }""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("ip", "192.168.1.1")
                    .containsEntry("level", "INFO")
                    .containsEntry("message", "Request processed")
                    .doesNotContainKey("client_ip");
        }
    }

    @Nested
    @DisplayName("parseAll")
    class ParseAll {

        @Test
        @DisplayName("should parse multiple lines with mixed results")
        void shouldParseMultipleLines() {
            String rules = """
                    {"pattern":"%{IP:ip} %{WORD:method}"}""";

            var results = engine.parseAll(
                    List.of(
                            "192.168.1.1 GET",
                            "not matching",
                            "10.0.0.1 POST"
                    ),
                    rules
            );

            assertThat(results).hasSize(3);
            assertThat(results.get(0).getParsed()).containsEntry("ip", "192.168.1.1");
            assertThat(results.get(1).getError()).isNotNull();
            assertThat(results.get(2).getParsed()).containsEntry("method", "POST");
        }
    }
}

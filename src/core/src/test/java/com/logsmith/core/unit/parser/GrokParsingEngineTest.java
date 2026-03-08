package com.logsmith.core.unit.parser;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logsmith.core.parser.GrokParsingEngine;
import com.logsmith.core.parser.ParsingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GrokParsingEngineTest {

    private GrokParsingEngine engine;

    @BeforeEach
    void setUp() {
        engine = new GrokParsingEngine(new ObjectMapper());
    }

    @Nested
    @DisplayName("Basic grok parsing")
    class BasicParsing {

        @Test
        @DisplayName("should parse with COMMONAPACHELOG pattern")
        void shouldParseApacheLog() {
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
    }

    @Nested
    @DisplayName("Field mappings")
    class FieldMappings {

        @Test
        @DisplayName("should rename fields via mappings")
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
                    java.util.List.of(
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

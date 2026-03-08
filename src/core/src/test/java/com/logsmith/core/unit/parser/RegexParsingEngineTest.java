package com.logsmith.core.unit.parser;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logsmith.core.parser.ParsingException;
import com.logsmith.core.parser.RegexParsingEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegexParsingEngineTest {

    private RegexParsingEngine engine;

    @BeforeEach
    void setUp() {
        engine = new RegexParsingEngine(new ObjectMapper());
    }

    @Nested
    @DisplayName("Basic regex parsing")
    class BasicParsing {

        @Test
        @DisplayName("should extract named groups from regex")
        void shouldExtractNamedGroups() {
            String input = "2024-01-15 INFO Request processed successfully";
            String rules = """
                    {"pattern":"^(?<timestamp>\\\\S+) (?<level>\\\\w+) (?<message>.+)$"}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("timestamp", "2024-01-15")
                    .containsEntry("level", "INFO")
                    .containsEntry("message", "Request processed successfully");
        }

        @Test
        @DisplayName("should throw when pattern does not match")
        void shouldThrowOnNoMatch() {
            String rules = """
                    {"pattern":"^(?<ip>\\\\d+\\\\.\\\\d+\\\\.\\\\d+\\\\.\\\\d+)$"}""";

            assertThatThrownBy(() -> engine.parse("not an ip", rules))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Pattern did not match");
        }

        @Test
        @DisplayName("should throw when rules are null")
        void shouldThrowOnNullRules() {
            assertThatThrownBy(() -> engine.parse("some line", null))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Regex parsing rules are required");
        }

        @Test
        @DisplayName("should throw when pattern is blank")
        void shouldThrowOnBlankPattern() {
            assertThatThrownBy(() -> engine.parse("some line", """
                    {"pattern":""}"""))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Regex pattern is required");
        }
    }

    @Nested
    @DisplayName("Flags")
    class Flags {

        @Test
        @DisplayName("should support CASE_INSENSITIVE flag")
        void shouldSupportCaseInsensitive() {
            String input = "ERROR something happened";
            String rules = """
                    {"pattern":"^(?<level>error) (?<message>.+)$","flags":["CASE_INSENSITIVE"]}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result).containsEntry("level", "ERROR");
        }

        @Test
        @DisplayName("should support combined flags")
        void shouldSupportCombinedFlags() {
            String input = "error Something Bad Happened";
            String rules = """
                    {"pattern":"^(?<level>ERROR) (?<message>.+)$","flags":["CASE_INSENSITIVE"]}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("level", "error")
                    .containsEntry("message", "Something Bad Happened");
        }

        @Test
        @DisplayName("should work without flags")
        void shouldWorkWithoutFlags() {
            String input = "2024-01-15 INFO";
            String rules = """
                    {"pattern":"^(?<timestamp>\\\\S+) (?<level>\\\\w+)$"}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result).containsEntry("level", "INFO");
        }
    }

    @Nested
    @DisplayName("Field mappings")
    class FieldMappings {

        @Test
        @DisplayName("should rename and drop fields")
        void shouldRenameAndDropFields() {
            String input = "2024-01-15 INFO debug-data Request ok";
            String rules = """
                    {
                      "pattern":"^(?<timestamp>\\\\S+) (?<level>\\\\w+) (?<debug>\\\\S+) (?<message>.+)$",
                      "fieldMappings":[
                        {"sourceField":"level","action":"KEEP","rename":"severity"},
                        {"sourceField":"debug","action":"DROP","rename":null}
                      ]
                    }""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("severity", "INFO")
                    .containsEntry("timestamp", "2024-01-15")
                    .containsEntry("message", "Request ok")
                    .doesNotContainKey("level")
                    .doesNotContainKey("debug");
        }
    }

    @Nested
    @DisplayName("Named group extraction via parsing")
    class NamedGroups {

        @Test
        @DisplayName("should extract multiple named groups")
        void shouldExtractMultipleGroups() {
            String input = "2024-01-15 INFO Request processed";
            String rules = """
                    {"pattern":"^(?<timestamp>\\\\S+) (?<level>\\\\w+) (?<message>.+)$"}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result).hasSize(3);
            assertThat(result).containsKeys("timestamp", "level", "message");
        }

        @Test
        @DisplayName("should handle single named group")
        void shouldHandleSingleGroup() {
            String input = "hello world";
            String rules = """
                    {"pattern":"^(?<word>\\\\w+)"}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result).containsEntry("word", "hello");
        }
    }

    @Nested
    @DisplayName("parseAll")
    class ParseAll {

        @Test
        @DisplayName("should handle mixed success and failure")
        void shouldHandleMixedResults() {
            String rules = """
                    {"pattern":"^(?<timestamp>\\\\S+) (?<level>\\\\w+)$"}""";

            var results = engine.parseAll(
                    List.of("2024-01-15 INFO", "bad line !!!", "2024-01-16 ERROR"),
                    rules
            );

            assertThat(results).hasSize(3);
            assertThat(results.get(0).getParsed()).containsEntry("level", "INFO");
            assertThat(results.get(1).getError()).isNotNull();
            assertThat(results.get(2).getParsed()).containsEntry("level", "ERROR");
        }
    }
}

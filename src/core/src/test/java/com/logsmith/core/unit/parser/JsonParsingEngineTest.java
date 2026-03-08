package com.logsmith.core.unit.parser;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logsmith.core.parser.JsonParsingEngine;
import com.logsmith.core.parser.ParsingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonParsingEngineTest {

    private JsonParsingEngine engine;

    @BeforeEach
    void setUp() {
        engine = new JsonParsingEngine(new ObjectMapper());
    }

    @Nested
    @DisplayName("Basic JSON parsing")
    class BasicParsing {

        @Test
        @DisplayName("should parse simple JSON object")
        void shouldParseSimpleJson() {
            String input = """
                    {"level":"INFO","message":"Request processed","status":200}""";

            Map<String, Object> result = engine.parse(input, null);

            assertThat(result)
                    .containsEntry("level", "INFO")
                    .containsEntry("message", "Request processed")
                    .containsEntry("status", 200);
        }

        @Test
        @DisplayName("should parse nested JSON without rules")
        void shouldParseNestedJson() {
            String input = """
                    {"level":"INFO","context":{"requestId":"abc","userId":42}}""";

            Map<String, Object> result = engine.parse(input, null);

            assertThat(result).containsKey("context");
            @SuppressWarnings("unchecked")
            Map<String, Object> context = (Map<String, Object>) result.get("context");
            assertThat(context).containsEntry("requestId", "abc");
        }

        @Test
        @DisplayName("should throw on invalid JSON input")
        void shouldThrowOnInvalidJson() {
            assertThatThrownBy(() -> engine.parse("not json", null))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Invalid JSON");
        }
    }

    @Nested
    @DisplayName("Flattening")
    class Flattening {

        @Test
        @DisplayName("should flatten nested objects to configured depth")
        void shouldFlattenToDepth() {
            String input = """
                    {"level":"INFO","context":{"requestId":"abc","nested":{"deep":"value"}}}""";
            String rules = """
                    {"flattenDepth":1,"dropUnmapped":false}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("level", "INFO")
                    .containsEntry("context.requestId", "abc")
                    .containsKey("context.nested");
        }

        @Test
        @DisplayName("should flatten deeply when depth is high")
        void shouldFlattenDeeply() {
            String input = """
                    {"a":{"b":{"c":"deep"}}}""";
            String rules = """
                    {"flattenDepth":5,"dropUnmapped":false}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result).containsEntry("a.b.c", "deep");
        }

        @Test
        @DisplayName("should not flatten when depth is 0")
        void shouldNotFlattenWhenZero() {
            String input = """
                    {"a":{"b":"nested"}}""";
            String rules = """
                    {"flattenDepth":0,"dropUnmapped":false}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result).containsKey("a");
            @SuppressWarnings("unchecked")
            Map<String, Object> nested = (Map<String, Object>) result.get("a");
            assertThat(nested).containsEntry("b", "nested");
        }
    }

    @Nested
    @DisplayName("Field mappings")
    class FieldMappings {

        @Test
        @DisplayName("should keep and rename fields")
        void shouldKeepAndRename() {
            String input = """
                    {"level":"INFO","msg":"hello","debug":"trace"}""";
            String rules = """
                    {
                      "flattenDepth":0,
                      "dropUnmapped":true,
                      "fields":[
                        {"sourcePath":"level","action":"KEEP","rename":"severity"},
                        {"sourcePath":"msg","action":"KEEP","rename":null},
                        {"sourcePath":"debug","action":"DROP","rename":null}
                      ]
                    }""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("severity", "INFO")
                    .containsEntry("msg", "hello")
                    .doesNotContainKey("debug")
                    .doesNotContainKey("level");
        }

        @Test
        @DisplayName("should drop unmapped fields when configured")
        void shouldDropUnmapped() {
            String input = """
                    {"level":"INFO","extra":"data","other":"stuff"}""";
            String rules = """
                    {
                      "flattenDepth":0,
                      "dropUnmapped":true,
                      "fields":[
                        {"sourcePath":"level","action":"KEEP","rename":null}
                      ]
                    }""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("level", "INFO")
                    .hasSize(1);
        }

        @Test
        @DisplayName("should keep unmapped fields when not configured to drop")
        void shouldKeepUnmapped() {
            String input = """
                    {"level":"INFO","extra":"data"}""";
            String rules = """
                    {
                      "flattenDepth":0,
                      "dropUnmapped":false,
                      "fields":[
                        {"sourcePath":"level","action":"KEEP","rename":"severity"}
                      ]
                    }""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("severity", "INFO")
                    .containsEntry("extra", "data");
        }
    }

    @Nested
    @DisplayName("parseAll")
    class ParseAll {

        @Test
        @DisplayName("should parse multiple lines with success and failure")
        void shouldParseMultipleLines() {
            var results = engine.parseAll(
                    java.util.List.of(
                            """
                            {"level":"INFO"}""",
                            "not json",
                            """
                            {"level":"ERROR"}"""
                    ),
                    null
            );

            assertThat(results).hasSize(3);
            assertThat(results.get(0).getError()).isNull();
            assertThat(results.get(0).getLineNumber()).isEqualTo(1);
            assertThat(results.get(1).getError()).contains("Invalid JSON");
            assertThat(results.get(1).getLineNumber()).isEqualTo(2);
            assertThat(results.get(2).getError()).isNull();
            assertThat(results.get(2).getLineNumber()).isEqualTo(3);
        }
    }
}

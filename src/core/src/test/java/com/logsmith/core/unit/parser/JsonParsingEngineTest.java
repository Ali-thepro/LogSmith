package com.logsmith.core.unit.parser;

import com.logsmith.core.parser.JsonParsingEngine;
import com.logsmith.core.parser.ParsingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonParsingEngineTest {

    private JsonParsingEngine engine;

    @BeforeEach
    void setUp() {
        engine = new JsonParsingEngine(JsonMapper.builder().build());
    }

    @Nested
    @DisplayName("Basic JSON parsing")
    class BasicParsing {

        @Test
        @DisplayName("should parse a valid JSON line")
        void shouldParseValidJsonLine() {
            String input = """
                    {"level":"INFO","message":"Request processed","status":200}""";

            Map<String, Object> result = engine.parse(input, null);

            assertThat(result)
                    .containsEntry("level", "INFO")
                    .containsEntry("message", "Request processed")
                    .containsEntry("status", 200);
        }

        @Test
        @DisplayName("should parse JSON with leading whitespace (H5 trim fix)")
        void shouldParseJsonWithLeadingWhitespace() {
            String input = "   {\"level\":\"WARN\",\"msg\":\"trimmed\"}";

            Map<String, Object> result = engine.parse(input, null);

            assertThat(result)
                    .containsEntry("level", "WARN")
                    .containsEntry("msg", "trimmed");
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
        @DisplayName("should throw ParsingException on invalid JSON")
        void shouldThrowOnInvalidJson() {
            assertThatThrownBy(() -> engine.parse("not json at all", null))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Invalid JSON");
        }

        @Test
        @DisplayName("should return raw map when rules are null")
        void shouldReturnRawMapWhenRulesNull() {
            String input = """
                    {"a":"1","b":"2"}""";

            Map<String, Object> result = engine.parse(input, null);

            assertThat(result)
                    .containsEntry("a", "1")
                    .containsEntry("b", "2")
                    .hasSize(2);
        }

        @Test
        @DisplayName("should return raw map when rules are blank")
        void shouldReturnRawMapWhenRulesBlank() {
            String input = """
                    {"a":"1","b":"2"}""";

            Map<String, Object> result = engine.parse(input, "   ");

            assertThat(result)
                    .containsEntry("a", "1")
                    .containsEntry("b", "2")
                    .hasSize(2);
        }
    }

    @Nested
    @DisplayName("Flattening")
    class Flattening {

        @Test
        @DisplayName("should flatten nested objects to depth 1")
        void shouldFlattenToDepthOne() {
            String input = """
                    {"level":"INFO","context":{"requestId":"abc","nested":{"deep":"value"}}}""";
            String rules = """
                    {"flattenDepth":1,"dropUnmapped":false}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("level", "INFO")
                    .containsEntry("context.requestId", "abc")
                    .containsKey("context.nested");
            // At depth 1, context.nested is still a Map (not flattened further)
            assertThat(result.get("context.nested")).isInstanceOf(Map.class);
        }

        @Test
        @DisplayName("should flatten nested objects to depth 2")
        void shouldFlattenToDepthTwo() {
            String input = """
                    {"a":{"b":{"c":"deep"}}}""";
            String rules = """
                    {"flattenDepth":2,"dropUnmapped":false}""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result).containsEntry("a.b.c", "deep");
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
        @DisplayName("should KEEP and rename fields")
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
        @DisplayName("should DROP fields via field mapping")
        void shouldDropFields() {
            String input = """
                    {"keep_me":"yes","drop_me":"no","also_drop":"gone"}""";
            String rules = """
                    {
                      "flattenDepth":0,
                      "dropUnmapped":false,
                      "fields":[
                        {"sourcePath":"drop_me","action":"DROP","rename":null},
                        {"sourcePath":"also_drop","action":"DROP","rename":null}
                      ]
                    }""";

            Map<String, Object> result = engine.parse(input, rules);

            assertThat(result)
                    .containsEntry("keep_me", "yes")
                    .doesNotContainKey("drop_me")
                    .doesNotContainKey("also_drop");
        }

        @Test
        @DisplayName("should drop unmapped fields when dropUnmapped is true")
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
        @DisplayName("should keep unmapped fields when dropUnmapped is false")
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

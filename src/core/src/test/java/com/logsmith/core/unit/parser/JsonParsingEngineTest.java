package com.logsmith.core.unit.parser;

import com.logsmith.core.parser.JsonParsingEngine;
import com.logsmith.core.parser.ParsingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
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

            assertThat(result)
                    .containsEntry("context.requestId", "abc")
                    .containsEntry("context.userId", 42);
        }

        @Test
        @DisplayName("should throw ParsingException on invalid JSON")
        void shouldThrowOnInvalidJson() {
            assertThatThrownBy(() -> engine.parse("not json at all", null))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Invalid JSON");
        }

        @Test
        @DisplayName("should return flattened map when rules are null")
        void shouldReturnFlattenedMapWhenRulesNull() {
            String input = """
                    {"a":"1","b":"2"}""";

            Map<String, Object> result = engine.parse(input, null);

            assertThat(result)
                    .containsEntry("a", "1")
                    .containsEntry("b", "2")
                    .hasSize(2);
        }

        @Test
        @DisplayName("should return flattened map when rules are blank")
        void shouldReturnFlattenedMapWhenRulesBlank() {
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
    @DisplayName("Always-flatten behavior")
    class AlwaysFlatten {

        @Test
        @DisplayName("should flatten deeply nested JSON (4+ levels) to dot-delimited keys")
        void shouldFlattenDeeplyNestedJson() {
            String input = """
                    {"a":{"b":{"c":{"d":"value"}}}}""";

            Map<String, Object> result = engine.parse(input, null);

            assertThat(result)
                    .containsEntry("a.b.c.d", "value")
                    .hasSize(1);
        }

        @Test
        @DisplayName("should flatten mixed types: nested objects + arrays + strings at various depths")
        void shouldFlattenMixedTypes() {
            String input = """
                    {
                      "level": "INFO",
                      "context": {
                        "requestId": "abc-123",
                        "user": {
                          "id": 42,
                          "roles": ["admin", "user"]
                        }
                      },
                      "tags": ["web", "api"],
                      "duration": 150
                    }""";

            Map<String, Object> result = engine.parse(input, null);

            assertThat(result)
                    .containsEntry("level", "INFO")
                    .containsEntry("context.requestId", "abc-123")
                    .containsEntry("context.user.id", 42)
                    .containsEntry("duration", 150);

            // Arrays are kept as leaf values, not flattened further
            assertThat(result.get("context.user.roles")).isInstanceOf(List.class);
            @SuppressWarnings("unchecked")
            List<String> roles = (List<String>) result.get("context.user.roles");
            assertThat(roles).containsExactly("admin", "user");

            assertThat(result.get("tags")).isInstanceOf(List.class);
            @SuppressWarnings("unchecked")
            List<String> tags = (List<String>) result.get("tags");
            assertThat(tags).containsExactly("web", "api");
        }

        @Test
        @DisplayName("should keep arrays as leaf values (not flatten further)")
        void shouldKeepArraysAsLeafValues() {
            String input = """
                    {"data":{"items":[1,2,3],"nested":{"list":["a","b"]}}}""";

            Map<String, Object> result = engine.parse(input, null);

            assertThat(result.get("data.items")).isInstanceOf(List.class);
            @SuppressWarnings("unchecked")
            List<Integer> items = (List<Integer>) result.get("data.items");
            assertThat(items).containsExactly(1, 2, 3);

            assertThat(result.get("data.nested.list")).isInstanceOf(List.class);
            @SuppressWarnings("unchecked")
            List<String> nestedList = (List<String>) result.get("data.nested.list");
            assertThat(nestedList).containsExactly("a", "b");
        }

        @Test
        @DisplayName("should pass through top-level flat JSON normally")
        void shouldPassThroughFlatJsonNormally() {
            String input = """
                    {"name":"test","status":"ok","count":5}""";

            Map<String, Object> result = engine.parse(input, null);

            assertThat(result)
                    .containsEntry("name", "test")
                    .containsEntry("status", "ok")
                    .containsEntry("count", 5)
                    .hasSize(3);
        }

        @Test
        @DisplayName("should handle empty nested objects gracefully")
        void shouldHandleEmptyNestedObjects() {
            String input = """
                    {"level":"INFO","metadata":{},"context":{"extra":{}}}""";

            Map<String, Object> result = engine.parse(input, null);

            assertThat(result)
                    .containsEntry("level", "INFO");
            // Empty nested objects produce no keys since there is nothing to flatten into
            assertThat(result).doesNotContainKey("metadata");
            assertThat(result).doesNotContainKey("context.extra");
        }

        @Test
        @DisplayName("should flatten 5 levels deep without issue")
        void shouldFlattenFiveLevelsDeep() {
            String input = """
                    {"l1":{"l2":{"l3":{"l4":{"l5":"deep-value"}}}}}""";

            Map<String, Object> result = engine.parse(input, null);

            assertThat(result)
                    .containsEntry("l1.l2.l3.l4.l5", "deep-value")
                    .hasSize(1);
        }

        @Test
        @DisplayName("should flatten multiple branches at different depths")
        void shouldFlattenMultipleBranches() {
            String input = """
                    {
                      "shallow": "value1",
                      "mid": {"key": "value2"},
                      "deep": {"a": {"b": {"c": "value3"}}}
                    }""";

            Map<String, Object> result = engine.parse(input, null);

            assertThat(result)
                    .containsEntry("shallow", "value1")
                    .containsEntry("mid.key", "value2")
                    .containsEntry("deep.a.b.c", "value3")
                    .hasSize(3);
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

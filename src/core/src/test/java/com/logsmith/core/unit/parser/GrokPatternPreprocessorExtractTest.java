package com.logsmith.core.unit.parser;

import com.logsmith.core.parser.GrokPatternPreprocessor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class GrokPatternPreprocessorExtractTest {

    @Nested
    @DisplayName("extractNamedFields")
    class ExtractNamedFields {

        @Test
        @DisplayName("should extract named fields from pattern with multiple named captures")
        void shouldExtractMultipleNamedFields() {
            Set<String> fields = GrokPatternPreprocessor.extractNamedFields(
                    "%{TIMESTAMP_ISO8601:ts} %{WORD:level}");

            assertThat(fields).containsExactlyInAnyOrder("ts", "level");
        }

        @Test
        @DisplayName("should return empty set for bare pattern with no names")
        void shouldReturnEmptyForBarePattern() {
            Set<String> fields = GrokPatternPreprocessor.extractNamedFields("%{IP}");

            assertThat(fields).isEmpty();
        }

        @Test
        @DisplayName("should extract named field from %{IP:source_ip}")
        void shouldExtractSingleNamedField() {
            Set<String> fields = GrokPatternPreprocessor.extractNamedFields("%{IP:source_ip}");

            assertThat(fields).containsExactly("source_ip");
        }

        @Test
        @DisplayName("should return empty set for null input")
        void shouldReturnEmptyForNull() {
            Set<String> fields = GrokPatternPreprocessor.extractNamedFields(null);

            assertThat(fields).isEmpty();
        }

        @Test
        @DisplayName("should return empty set for empty string")
        void shouldReturnEmptyForEmptyString() {
            Set<String> fields = GrokPatternPreprocessor.extractNamedFields("");

            assertThat(fields).isEmpty();
        }

        @Test
        @DisplayName("should return empty set for blank string")
        void shouldReturnEmptyForBlankString() {
            Set<String> fields = GrokPatternPreprocessor.extractNamedFields("   ");

            assertThat(fields).isEmpty();
        }

        @Test
        @DisplayName("should handle mix of bare and named patterns")
        void shouldHandleMixOfBareAndNamed() {
            Set<String> fields = GrokPatternPreprocessor.extractNamedFields(
                    "%{IP} %{WORD:action} %{NUMBER} %{GREEDYDATA:message}");

            assertThat(fields).containsExactlyInAnyOrder("action", "message");
        }

        @Test
        @DisplayName("should handle pattern with type hint (%{PATTERN:name:type})")
        void shouldHandlePatternWithTypeHint() {
            Set<String> fields = GrokPatternPreprocessor.extractNamedFields(
                    "%{NUMBER:pid:int} %{WORD:level}");

            assertThat(fields).containsExactlyInAnyOrder("pid", "level");
        }

        @Test
        @DisplayName("should extract all fields from complex Spring Boot pattern")
        void shouldExtractFieldsFromSpringBootPattern() {
            String pattern = "%{TIMESTAMP_ISO8601:timestamp} %{LOGLEVEL:level} %{NUMBER:pid} --- [%{DATA:app}] [%{DATA:thread}] %{DATA:logger} : %{GREEDYDATA:message}";

            Set<String> fields = GrokPatternPreprocessor.extractNamedFields(pattern);

            assertThat(fields).containsExactlyInAnyOrder(
                    "timestamp", "level", "pid", "app", "thread", "logger", "message");
        }

        @Test
        @DisplayName("should not include duplicate fields")
        void shouldNotIncludeDuplicates() {
            Set<String> fields = GrokPatternPreprocessor.extractNamedFields(
                    "%{WORD:name} %{WORD:name}");

            assertThat(fields).containsExactly("name");
            assertThat(fields).hasSize(1);
        }

        @Test
        @DisplayName("should return empty set for pattern with only literal text")
        void shouldReturnEmptyForLiteralOnly() {
            Set<String> fields = GrokPatternPreprocessor.extractNamedFields("hello world --- [test]");

            assertThat(fields).isEmpty();
        }
    }
}

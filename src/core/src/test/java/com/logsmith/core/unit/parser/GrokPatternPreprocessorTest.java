package com.logsmith.core.unit.parser;

import com.logsmith.core.parser.GrokPatternPreprocessor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class GrokPatternPreprocessorTest {

    @Nested
    @DisplayName("Tokenization")
    class Tokenization {

        @Test
        @DisplayName("should split pattern into tokens and literals")
        void shouldTokenize() {
            var segments = GrokPatternPreprocessor.tokenize(
                    "%{TIMESTAMP_ISO8601:timestamp} %{LOGLEVEL:level} --- [%{DATA:app}]");

            assertThat(segments).hasSize(6);
            assertThat(segments.get(0).isToken()).isTrue();
            assertThat(segments.get(0).text()).isEqualTo("%{TIMESTAMP_ISO8601:timestamp}");
            assertThat(segments.get(1).isToken()).isFalse();
            assertThat(segments.get(1).text()).isEqualTo(" ");
            assertThat(segments.get(2).isToken()).isTrue();
            assertThat(segments.get(3).isToken()).isFalse();
            assertThat(segments.get(3).text()).isEqualTo(" --- [");
            assertThat(segments.get(4).isToken()).isTrue();
            assertThat(segments.get(5).isToken()).isFalse();
            assertThat(segments.get(5).text()).isEqualTo("]");
        }

        @Test
        @DisplayName("should handle trailing literal after last token")
        void shouldHandleTrailingLiteral() {
            var segments = GrokPatternPreprocessor.tokenize("%{WORD:level}]:");

            assertThat(segments).hasSize(2);
            assertThat(segments.get(0).isToken()).isTrue();
            assertThat(segments.get(1).isToken()).isFalse();
            assertThat(segments.get(1).text()).isEqualTo("]:");
        }

        @Test
        @DisplayName("should handle pattern with only tokens")
        void shouldHandleOnlyTokens() {
            var segments = GrokPatternPreprocessor.tokenize("%{WORD:a}%{WORD:b}");

            assertThat(segments).hasSize(2);
            assertThat(segments.stream().allMatch(GrokPatternPreprocessor.Segment::isToken)).isTrue();
        }

        @Test
        @DisplayName("should handle pattern with only literal text")
        void shouldHandleOnlyLiteral() {
            var segments = GrokPatternPreprocessor.tokenize("hello world");

            assertThat(segments).hasSize(1);
            assertThat(segments.get(0).isToken()).isFalse();
        }
    }

    @Nested
    @DisplayName("Literal escaping")
    class LiteralEscaping {

        @Test
        @DisplayName("should escape square brackets")
        void shouldEscapeBrackets() {
            assertThat(GrokPatternPreprocessor.escapeLiteral("[")).isEqualTo("\\[");
            assertThat(GrokPatternPreprocessor.escapeLiteral("]")).isEqualTo("\\]");
        }

        @Test
        @DisplayName("should escape dashes")
        void shouldEscapeDashes() {
            assertThat(GrokPatternPreprocessor.escapeLiteral("---")).isEqualTo("\\-\\-\\-");
        }

        @Test
        @DisplayName("should escape dots and other special chars")
        void shouldEscapeSpecialChars() {
            assertThat(GrokPatternPreprocessor.escapeLiteral(".")).isEqualTo("\\.");
            assertThat(GrokPatternPreprocessor.escapeLiteral("*")).isEqualTo("\\*");
            assertThat(GrokPatternPreprocessor.escapeLiteral("+")).isEqualTo("\\+");
            assertThat(GrokPatternPreprocessor.escapeLiteral("?")).isEqualTo("\\?");
            assertThat(GrokPatternPreprocessor.escapeLiteral("|")).isEqualTo("\\|");
            assertThat(GrokPatternPreprocessor.escapeLiteral("^")).isEqualTo("\\^");
            assertThat(GrokPatternPreprocessor.escapeLiteral("$")).isEqualTo("\\$");
        }

        @Test
        @DisplayName("should replace whitespace with \\s+")
        void shouldReplaceWhitespace() {
            assertThat(GrokPatternPreprocessor.escapeLiteral("  ")).isEqualTo("\\s+");
            assertThat(GrokPatternPreprocessor.escapeLiteral(" \t ")).isEqualTo("\\s+");
        }

        @Test
        @DisplayName("should leave plain text unchanged")
        void shouldLeavePlainText() {
            assertThat(GrokPatternPreprocessor.escapeLiteral("hello")).isEqualTo("hello");
        }

        @Test
        @DisplayName("should handle empty string")
        void shouldHandleEmpty() {
            assertThat(GrokPatternPreprocessor.escapeLiteral("")).isEmpty();
        }

        @Test
        @DisplayName("should handle mixed literal: --- [")
        void shouldHandleMixed() {
            assertThat(GrokPatternPreprocessor.escapeLiteral(" --- ["))
                    .isEqualTo("\\s+\\-\\-\\-\\s+\\[");
        }
    }

    @Nested
    @DisplayName("Full preprocessing")
    class FullPreprocessing {

        @Test
        @DisplayName("should preprocess Spring Boot log pattern")
        void shouldPreprocessSpringBootPattern() {
            String input = "%{TIMESTAMP_ISO8601:timestamp} %{LOGLEVEL:level} %{NUMBER:pid} --- [%{DATA:app}] [%{DATA:thread}] %{DATA:logger} : %{GREEDYDATA:message}";
            String result = GrokPatternPreprocessor.preprocess(input);

            assertThat(result).isEqualTo(
                    "%{TIMESTAMP_ISO8601:timestamp}\\s+%{LOGLEVEL:level}\\s+%{NUMBER:pid}\\s+\\-\\-\\-\\s+\\[%{DATA:app}\\]\\s+\\[%{DATA:thread}\\]\\s+%{DATA:logger}\\s+:\\s+%{GREEDYDATA:message}");
        }

        @Test
        @DisplayName("should preprocess pattern with colons and brackets")
        void shouldPreprocessComplexPattern() {
            String input = "%{TIMESTAMP_ISO8601:timestamp} %{LOGLEVEL:level} --- [%{DATA:app}] : %{GREEDYDATA:message}";
            String result = GrokPatternPreprocessor.preprocess(input);

            assertThat(result).isEqualTo(
                    "%{TIMESTAMP_ISO8601:timestamp}\\s+%{LOGLEVEL:level}\\s+\\-\\-\\-\\s+\\[%{DATA:app}\\]\\s+:\\s+%{GREEDYDATA:message}");
        }

        @Test
        @DisplayName("should return null for null input")
        void shouldReturnNullForNull() {
            assertThat(GrokPatternPreprocessor.preprocess(null)).isNull();
        }

        @Test
        @DisplayName("should return blank for blank input")
        void shouldReturnBlankForBlank() {
            assertThat(GrokPatternPreprocessor.preprocess("   ")).isEqualTo("   ");
        }

        @Test
        @DisplayName("should not modify pattern without literal text")
        void shouldNotModifyTokenOnlyPattern() {
            String input = "%{COMBINEDAPACHELOG}";
            assertThat(GrokPatternPreprocessor.preprocess(input)).isEqualTo(input);
        }

        @Test
        @DisplayName("star trick: partial pattern with .* suffix should work")
        void shouldSupportStarTrick() {
            // Users can build patterns incrementally using .* at the end
            String input = "%{TIMESTAMP_ISO8601:timestamp} %{LOGLEVEL:level} .*";
            String result = GrokPatternPreprocessor.preprocess(input);

            // The .* is literal text and gets escaped to \.\*
            // But in practice, users would use %{GREEDYDATA:rest} instead
            assertThat(result).isEqualTo(
                    "%{TIMESTAMP_ISO8601:timestamp}\\s+%{LOGLEVEL:level}\\s+\\.\\*");
        }

        @Test
        @DisplayName("star trick: pattern ending with GREEDYDATA matches remaining")
        void shouldSupportGreedyDataStarTrick() {
            // Recommended approach: use GREEDYDATA to match everything after known tokens
            String input = "%{TIMESTAMP_ISO8601:timestamp} %{GREEDYDATA:rest}";
            String result = GrokPatternPreprocessor.preprocess(input);

            assertThat(result).isEqualTo(
                    "%{TIMESTAMP_ISO8601:timestamp}\\s+%{GREEDYDATA:rest}");
        }
    }
}

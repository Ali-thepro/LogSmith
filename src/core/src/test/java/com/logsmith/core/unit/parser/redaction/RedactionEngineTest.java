package com.logsmith.core.unit.parser.redaction;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.logsmith.core.dto.parser.RedactionRulesDto;
import com.logsmith.core.dto.parser.RedactionRulesDto.RedactionRule;
import com.logsmith.core.dto.parser.RedactionRulesDto.RedactionScope;
import com.logsmith.core.dto.parser.RedactionRulesDto.RedactionType;
import com.logsmith.core.parser.ParsingException;
import com.logsmith.core.parser.redaction.RedactionEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RedactionEngineTest {

    private RedactionEngine engine;

    @BeforeEach
    void setUp() {
        engine = new RedactionEngine(new ObjectMapper());
    }

    @Nested
    @DisplayName("Built-in redaction patterns")
    class BuiltInPatterns {

        @Test
        @DisplayName("should redact emails globally")
        void shouldRedactEmails() {
            Map<String, Object> parsed = new LinkedHashMap<>();
            parsed.put("message", "Contact user@example.com for help");
            parsed.put("from", "admin@test.org");

            RedactionRulesDto rules = RedactionRulesDto.builder()
                    .rules(List.of(RedactionRule.builder()
                            .id("email")
                            .type(RedactionType.BUILT_IN)
                            .builtInType("EMAIL")
                            .scope(RedactionScope.GLOBAL)
                            .enabled(true)
                            .build()))
                    .build();

            Map<String, Object> result = engine.applyRedaction(parsed, rules);

            assertThat(result.get("message")).isEqualTo("Contact [REDACTED_EMAIL] for help");
            assertThat(result.get("from")).isEqualTo("[REDACTED_EMAIL]");
        }

        @Test
        @DisplayName("should redact IPv4 addresses")
        void shouldRedactIpv4() {
            Map<String, Object> parsed = new LinkedHashMap<>();
            parsed.put("client_ip", "192.168.1.100");
            parsed.put("message", "Request from 10.0.0.1");

            RedactionRulesDto rules = RedactionRulesDto.builder()
                    .rules(List.of(RedactionRule.builder()
                            .id("ipv4")
                            .type(RedactionType.BUILT_IN)
                            .builtInType("IPV4")
                            .scope(RedactionScope.GLOBAL)
                            .enabled(true)
                            .build()))
                    .build();

            Map<String, Object> result = engine.applyRedaction(parsed, rules);

            assertThat(result.get("client_ip")).isEqualTo("[REDACTED_IP]");
            assertThat(result.get("message")).isEqualTo("Request from [REDACTED_IP]");
        }

        @Test
        @DisplayName("should redact SSNs")
        void shouldRedactSsns() {
            Map<String, Object> parsed = new LinkedHashMap<>();
            parsed.put("data", "SSN: 123-45-6789");

            RedactionRulesDto rules = RedactionRulesDto.builder()
                    .rules(List.of(RedactionRule.builder()
                            .id("ssn")
                            .type(RedactionType.BUILT_IN)
                            .builtInType("SSN")
                            .scope(RedactionScope.GLOBAL)
                            .enabled(true)
                            .build()))
                    .build();

            Map<String, Object> result = engine.applyRedaction(parsed, rules);

            assertThat(result.get("data")).isEqualTo("SSN: [REDACTED_SSN]");
        }

        @Test
        @DisplayName("should use custom replacement for built-in type")
        void shouldUseCustomReplacement() {
            Map<String, Object> parsed = new LinkedHashMap<>();
            parsed.put("email", "user@example.com");

            RedactionRulesDto rules = RedactionRulesDto.builder()
                    .rules(List.of(RedactionRule.builder()
                            .id("email")
                            .type(RedactionType.BUILT_IN)
                            .builtInType("EMAIL")
                            .replacement("***")
                            .scope(RedactionScope.GLOBAL)
                            .enabled(true)
                            .build()))
                    .build();

            Map<String, Object> result = engine.applyRedaction(parsed, rules);

            assertThat(result.get("email")).isEqualTo("***");
        }
    }

    @Nested
    @DisplayName("Custom redaction patterns")
    class CustomPatterns {

        @Test
        @DisplayName("should apply custom regex redaction")
        void shouldApplyCustomRedaction() {
            Map<String, Object> parsed = new LinkedHashMap<>();
            parsed.put("message", "api_key=sk-abc123 in request");

            RedactionRulesDto rules = RedactionRulesDto.builder()
                    .rules(List.of(RedactionRule.builder()
                            .id("api-key")
                            .type(RedactionType.CUSTOM)
                            .pattern("api_key=\\S+")
                            .replacement("api_key=[REDACTED]")
                            .scope(RedactionScope.GLOBAL)
                            .enabled(true)
                            .build()))
                    .build();

            Map<String, Object> result = engine.applyRedaction(parsed, rules);

            assertThat(result.get("message")).isEqualTo("api_key=[REDACTED] in request");
        }
    }

    @Nested
    @DisplayName("Scoped redaction")
    class ScopedRedaction {

        @Test
        @DisplayName("should only redact specified fields when scope is FIELD")
        void shouldRedactOnlySpecifiedFields() {
            Map<String, Object> parsed = new LinkedHashMap<>();
            parsed.put("message", "user@example.com sent request");
            parsed.put("from", "user@example.com");
            parsed.put("to", "admin@example.com");

            RedactionRulesDto rules = RedactionRulesDto.builder()
                    .rules(List.of(RedactionRule.builder()
                            .id("email-scoped")
                            .type(RedactionType.BUILT_IN)
                            .builtInType("EMAIL")
                            .scope(RedactionScope.FIELD)
                            .scopeFields(List.of("message"))
                            .enabled(true)
                            .build()))
                    .build();

            Map<String, Object> result = engine.applyRedaction(parsed, rules);

            assertThat(result.get("message")).isEqualTo("[REDACTED_EMAIL] sent request");
            assertThat(result.get("from")).isEqualTo("user@example.com");
            assertThat(result.get("to")).isEqualTo("admin@example.com");
        }
    }

    @Nested
    @DisplayName("Edge cases")
    class EdgeCases {

        @Test
        @DisplayName("should skip disabled rules")
        void shouldSkipDisabledRules() {
            Map<String, Object> parsed = new LinkedHashMap<>();
            parsed.put("email", "user@example.com");

            RedactionRulesDto rules = RedactionRulesDto.builder()
                    .rules(List.of(RedactionRule.builder()
                            .id("email")
                            .type(RedactionType.BUILT_IN)
                            .builtInType("EMAIL")
                            .scope(RedactionScope.GLOBAL)
                            .enabled(false)
                            .build()))
                    .build();

            Map<String, Object> result = engine.applyRedaction(parsed, rules);

            assertThat(result.get("email")).isEqualTo("user@example.com");
        }

        @Test
        @DisplayName("should return parsed map when redaction rules are null")
        void shouldReturnParsedWhenNull() {
            Map<String, Object> parsed = Map.of("key", "value");
            Map<String, Object> result = engine.applyRedaction(parsed, (String) null);
            assertThat(result).isEqualTo(parsed);
        }

        @Test
        @DisplayName("should not redact non-string values")
        void shouldNotRedactNonStrings() {
            Map<String, Object> parsed = new LinkedHashMap<>();
            parsed.put("count", 42);
            parsed.put("active", true);
            parsed.put("message", "test@example.com");

            RedactionRulesDto rules = RedactionRulesDto.builder()
                    .rules(List.of(RedactionRule.builder()
                            .id("email")
                            .type(RedactionType.BUILT_IN)
                            .builtInType("EMAIL")
                            .scope(RedactionScope.GLOBAL)
                            .enabled(true)
                            .build()))
                    .build();

            Map<String, Object> result = engine.applyRedaction(parsed, rules);

            assertThat(result.get("count")).isEqualTo(42);
            assertThat(result.get("active")).isEqualTo(true);
            assertThat(result.get("message")).isEqualTo("[REDACTED_EMAIL]");
        }

        @Test
        @DisplayName("should apply multiple rules in order")
        void shouldApplyMultipleRules() {
            Map<String, Object> parsed = new LinkedHashMap<>();
            parsed.put("message", "User user@example.com from 192.168.1.1");

            RedactionRulesDto rules = RedactionRulesDto.builder()
                    .rules(List.of(
                            RedactionRule.builder()
                                    .id("email")
                                    .type(RedactionType.BUILT_IN)
                                    .builtInType("EMAIL")
                                    .scope(RedactionScope.GLOBAL)
                                    .enabled(true)
                                    .build(),
                            RedactionRule.builder()
                                    .id("ipv4")
                                    .type(RedactionType.BUILT_IN)
                                    .builtInType("IPV4")
                                    .scope(RedactionScope.GLOBAL)
                                    .enabled(true)
                                    .build()
                    ))
                    .build();

            Map<String, Object> result = engine.applyRedaction(parsed, rules);

            assertThat(result.get("message").toString())
                    .contains("[REDACTED_EMAIL]")
                    .contains("[REDACTED_IP]")
                    .doesNotContain("user@example.com")
                    .doesNotContain("192.168.1.1");
        }

        @Test
        @DisplayName("should handle unknown built-in type gracefully")
        void shouldHandleUnknownBuiltInType() {
            Map<String, Object> parsed = new LinkedHashMap<>();
            parsed.put("data", "test");

            RedactionRulesDto rules = RedactionRulesDto.builder()
                    .rules(List.of(RedactionRule.builder()
                            .id("unknown")
                            .type(RedactionType.BUILT_IN)
                            .builtInType("NONEXISTENT")
                            .scope(RedactionScope.GLOBAL)
                            .enabled(true)
                            .build()))
                    .build();

            Map<String, Object> result = engine.applyRedaction(parsed, rules);

            assertThat(result.get("data")).isEqualTo("test");
        }

        @Test
        @DisplayName("should throw on invalid redaction rules JSON")
        void shouldThrowOnInvalidJson() {
            Map<String, Object> parsed = new LinkedHashMap<>();
            parsed.put("email", "user@example.com");

            assertThat(org.assertj.core.api.Assertions.catchThrowable(
                    () -> engine.applyRedaction(parsed, "not valid json")))
                    .isInstanceOf(ParsingException.class)
                    .hasMessageContaining("Invalid redaction rules configuration");
        }

        @Test
        @DisplayName("should handle redaction from JSON string")
        void shouldHandleJsonStringRules() {
            Map<String, Object> parsed = new LinkedHashMap<>();
            parsed.put("email", "user@example.com");

            String rulesJson = """
                    {
                      "rules": [{
                        "id": "email",
                        "type": "BUILT_IN",
                        "builtInType": "EMAIL",
                        "scope": "GLOBAL",
                        "enabled": true
                      }]
                    }""";

            Map<String, Object> result = engine.applyRedaction(parsed, rulesJson);

            assertThat(result.get("email")).isEqualTo("[REDACTED_EMAIL]");
        }
    }
}

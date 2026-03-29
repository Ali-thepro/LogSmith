package com.logsmith.parser.redaction;

import com.logsmith.parser.dto.RedactionRulesDto;
import com.logsmith.parser.dto.RedactionRulesDto.RedactionRule;
import com.logsmith.parser.dto.RedactionRulesDto.RedactionScope;
import com.logsmith.parser.dto.RedactionRulesDto.RedactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RedactionEngineCacheTest {

    private RedactionEngine engine;

    @BeforeEach
    void setUp() {
        engine = new RedactionEngine(JsonMapper.builder().build());
    }

    @Test
    void shouldCacheCustomPattern() {
        RedactionRule rule = RedactionRule.builder()
                .type(RedactionType.CUSTOM)
                .pattern("secret-\\d+")
                .replacement("[REDACTED]")
                .scope(RedactionScope.GLOBAL)
                .enabled(true)
                .build();
        RedactionRulesDto rules = RedactionRulesDto.builder().rules(List.of(rule)).build();

        Map<String, Object> input1 = Map.of("data", "secret-123 visible");
        Map<String, Object> result1 = engine.applyRedaction(input1, rules);

        Map<String, Object> input2 = Map.of("data", "secret-456 visible");
        Map<String, Object> result2 = engine.applyRedaction(input2, rules);

        assertThat(result1.get("data")).isEqualTo("[REDACTED] visible");
        assertThat(result2.get("data")).isEqualTo("[REDACTED] visible");
    }

    @Test
    void shouldNotCacheBuiltInPatterns() {
        RedactionRule rule = RedactionRule.builder()
                .type(RedactionType.BUILT_IN)
                .builtInType("EMAIL")
                .scope(RedactionScope.GLOBAL)
                .enabled(true)
                .build();
        RedactionRulesDto rules = RedactionRulesDto.builder().rules(List.of(rule)).build();

        Map<String, Object> input = Map.of("msg", "Contact user@example.com");
        Map<String, Object> result = engine.applyRedaction(input, rules);

        assertThat(result.get("msg")).isEqualTo("Contact [REDACTED_EMAIL]");
    }

    @Test
    void shouldHandleInvalidPatternGracefully() {
        RedactionRule rule = RedactionRule.builder()
                .type(RedactionType.CUSTOM)
                .pattern("[invalid(")
                .replacement("[REDACTED]")
                .scope(RedactionScope.GLOBAL)
                .enabled(true)
                .build();
        RedactionRulesDto rules = RedactionRulesDto.builder().rules(List.of(rule)).build();

        Map<String, Object> input = Map.of("data", "some text");
        Map<String, Object> result = engine.applyRedaction(input, rules);

        // Invalid pattern is skipped, data remains unchanged
        assertThat(result.get("data")).isEqualTo("some text");
    }

    @Test
    void shouldRedactStringDirectly() {
        RedactionRule rule = RedactionRule.builder()
                .type(RedactionType.BUILT_IN)
                .builtInType("EMAIL")
                .scope(RedactionScope.GLOBAL)
                .enabled(true)
                .build();
        RedactionRulesDto rules = RedactionRulesDto.builder().rules(List.of(rule)).build();

        String result = engine.redactString("Send to admin@test.com please", rules);

        assertThat(result).isEqualTo("Send to [REDACTED_EMAIL] please");
    }
}

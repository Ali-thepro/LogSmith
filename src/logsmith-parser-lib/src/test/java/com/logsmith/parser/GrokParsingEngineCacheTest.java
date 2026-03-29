package com.logsmith.parser;

import com.logsmith.parser.dto.GrokParsingRules;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class GrokParsingEngineCacheTest {

    private GrokParsingEngine engine;

    @BeforeEach
    void setUp() {
        engine = new GrokParsingEngine(JsonMapper.builder().build());
    }

    @Test
    void shouldCacheSamePattern() {
        String rules = """
                {"pattern": "%{WORD:level} %{GREEDYDATA:message}"}
                """;

        engine.parse("ERROR something went wrong", rules);
        engine.parse("INFO all is well", rules);

        // Both calls use the same pattern, so cache key should be the same
        GrokParsingRules parsed = GrokParsingRules.builder()
                .pattern("%{WORD:level} %{GREEDYDATA:message}")
                .build();
        String key1 = engine.computeCacheKey(parsed);
        String key2 = engine.computeCacheKey(parsed);
        assertThat(key1).isEqualTo(key2);
    }

    @Test
    void shouldCacheDifferentPatternsIndependently() {
        GrokParsingRules rules1 = GrokParsingRules.builder()
                .pattern("%{WORD:level} %{GREEDYDATA:message}")
                .build();
        GrokParsingRules rules2 = GrokParsingRules.builder()
                .pattern("%{IP:ip} %{WORD:method}")
                .build();

        String key1 = engine.computeCacheKey(rules1);
        String key2 = engine.computeCacheKey(rules2);

        assertThat(key1).isNotEqualTo(key2);
    }

    @Test
    void shouldIncludeCustomPatternsInCacheKey() {
        GrokParsingRules rulesNoCustom = GrokParsingRules.builder()
                .pattern("%{WORD:level}")
                .build();
        GrokParsingRules rulesWithCustom = GrokParsingRules.builder()
                .pattern("%{WORD:level}")
                .customPatterns(Map.of("CUSTOM", "\\d+"))
                .build();

        String key1 = engine.computeCacheKey(rulesNoCustom);
        String key2 = engine.computeCacheKey(rulesWithCustom);

        assertThat(key1).isNotEqualTo(key2);
    }

    @Test
    void shouldHandleConcurrentAccess() throws InterruptedException {
        String rules = """
                {"pattern": "%{WORD:level} %{GREEDYDATA:message}"}
                """;

        int threadCount = 10;
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successes = new AtomicInteger(0);

        try (ExecutorService executor = Executors.newFixedThreadPool(threadCount)) {
            for (int i = 0; i < threadCount; i++) {
                final String line = (i % 2 == 0 ? "ERROR " : "INFO ") + "message " + i;
                executor.submit(() -> {
                    try {
                        Map<String, Object> result = engine.parse(line, rules);
                        if (result != null && !result.isEmpty()) {
                            successes.incrementAndGet();
                        }
                    } finally {
                        latch.countDown();
                    }
                });
            }
            latch.await();
        }

        assertThat(successes.get()).isEqualTo(threadCount);
    }
}
